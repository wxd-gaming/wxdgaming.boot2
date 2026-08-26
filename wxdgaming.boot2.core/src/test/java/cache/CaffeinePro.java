package cache;

import com.github.benmanes.caffeine.cache.*;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import lombok.Builder;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import wxdgaming.boot2.core.timer.MyClock;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * 咖啡因缓存包装, 自带5s的套壳，防止缓存穿透
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-21 10:01
 */
public class CaffeinePro<K, V> implements Cache<K, V> {

    private final Cache<K, Hold> cache;
    private final LoadingCache<K, Hold> loadingCache;

    @Builder
    @SuppressWarnings("unchecked")
    public CaffeinePro(Duration expireAfterWrite, Duration expireAfterAccess, Duration expireAfterNull, CacheLoader<K, V> loader, RemovalListener<K, V> removalListener, boolean notScheduler) {
        Caffeine caffeine = Caffeine.newBuilder()
                .ticker(() -> System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(MyClock.TimeOffset.get()));
        if (expireAfterWrite == null && expireAfterAccess == null)
            throw new IllegalArgumentException("expireAfterWrite and expireAfterAccess null");
        if (expireAfterWrite != null && expireAfterAccess != null)
            throw new IllegalStateException("expireAfterWrite or expireAfterAccess can not be set");

        if (expireAfterNull == null)
            expireAfterNull = Duration.ofSeconds(5);

        Duration fExpireAfterNull = expireAfterNull;

        caffeine.expireAfter(new Expiry<K, Hold>() {
            @Override public long expireAfterCreate(K key, Hold value, long currentTime) {
                if (value.isNull())
                    return fExpireAfterNull.toNanos();/*5s*/

                if (expireAfterWrite != null)
                    return expireAfterWrite.toNanos();
                else
                    return expireAfterAccess.toNanos();
            }

            @Override public long expireAfterUpdate(K key, Hold value, long currentTime, long currentDuration) {
                if (value.isNull()) return fExpireAfterNull.toNanos();/*当更新比如 put 如果数据是空采用 5s 过期*/
                if (expireAfterWrite != null)
                    return expireAfterWrite.toNanos();
                else
                    return expireAfterAccess.toNanos();
            }

            @Override public long expireAfterRead(K key, Hold value, long currentTime, long currentDuration) {
                if (value.isNull()) return currentDuration;/*读取更新，如果内容是空保持上次的时间不变*/
                if (expireAfterWrite != null)
                    return currentDuration;
                else
                    return expireAfterAccess.toNanos();
            }
        });

        if (removalListener != null)
            caffeine.removalListener(new RemovalListener<K, Hold>() {
                @Override public void onRemoval(K key, Hold hold, RemovalCause removalCause) {
                    if (hold.isNull()) return;
                    removalListener.onRemoval(key, hold.value, removalCause);
                }
            });
        if (!notScheduler)
            caffeine.scheduler(Scheduler.systemScheduler());
        if (loader != null) {
            cache = loadingCache = caffeine.build((CacheLoader<K, Hold>) key -> new Hold(loader.load(key)));
        } else {
            cache = caffeine.build();
            loadingCache = null;
        }

    }

    @Nullable @Override public V getIfPresent(K key) {
        Hold ifPresent = cache.getIfPresent(key);
        if (ifPresent == null)
            return null;
        return ifPresent.value;
    }

    /**
     * 当构建的是 loadingcache 才可用
     *
     * @param key key
     */
    public V get(K key) {
        if (loadingCache != null) {
            Hold hold = loadingCache.get(key);
            if (hold == null)
                return null;
            return hold.value;
        }
        throw new IllegalStateException("cache is not loading");
    }

    @Override public V get(K key, Function<? super K, ? extends V> mappingFunction) {
        Hold hold = cache.get(key, k -> new Hold(mappingFunction.apply(key)));
        if (hold == null)
            return null;
        return hold.value;
    }

    @Override public Map<K, V> getAllPresent(Iterable<? extends K> keys) {
        Map<K, Hold> holdMap = cache.getAllPresent(keys);
        Map<K, V> valueMap = new java.util.HashMap<>(holdMap.size());
        holdMap.forEach((key, hold) -> {
            if (hold != null) {
                valueMap.put(key, hold.value);
            }
        });
        return valueMap;
    }

    @Override public Map<K, V> getAll(
            Iterable<? extends K> keys,
            Function<? super Set<? extends K>, ? extends Map<? extends K, ? extends V>> mappingFunction
    ) {
        Map<K, Hold> holdMap = cache.getAll(keys, missingKeys -> {
            Map<? extends K, ? extends V> valueMap = mappingFunction.apply(missingKeys);
            Map<K, Hold> result = new java.util.HashMap<>(valueMap.size());
            valueMap.forEach((key, value) -> result.put(key, new Hold(value)));
            return result;
        });

        Map<K, V> valueMap = new java.util.HashMap<>(holdMap.size());
        holdMap.forEach((key, hold) -> {
            if (hold != null) {
                valueMap.put(key, hold.value);
            }
        });
        return valueMap;
    }

    @Override public void put(K key, @NonNull V value) {
        cache.put(key, new Hold(value));
    }

    @Override public void putAll(Map<? extends K, ? extends V> map) {
        map.forEach(this::put);
    }

    @Override public void invalidate(K key) {
        cache.invalidate(key);
    }

    @Override public void invalidateAll(Iterable<? extends K> keys) {
        cache.invalidateAll(keys);
    }

    @Override public void invalidateAll() {
        cache.invalidateAll();
    }

    @Override public long estimatedSize() {
        return cache.estimatedSize();
    }

    @Override public CacheStats stats() {
        return cache.stats();
    }

    @Override public ConcurrentMap<K, V> asMap() {
        ConcurrentMap<K, Hold> map = cache.asMap();
        ConcurrentHashMap<K, V> kvs = new ConcurrentHashMap<>();
        for (Map.Entry<K, Hold> kHoldEntry : map.entrySet()) {
            if (kHoldEntry.getValue() != null)
                kvs.put(kHoldEntry.getKey(), kHoldEntry.getValue().value);
        }
        return kvs;
    }

    @Override public void cleanUp() {
        cache.cleanUp();
    }

    @Override public Policy<K, V> policy() {
        throw new UnsupportedOperationException("policy is not supported");
    }

    private class Hold {
        private final V value;

        public Hold(V value) {
            this.value = value;
        }

        public boolean isNull() {
            return value == null;
        }

    }

}

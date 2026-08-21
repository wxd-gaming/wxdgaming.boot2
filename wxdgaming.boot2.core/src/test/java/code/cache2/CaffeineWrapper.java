package code.cache2;

import com.github.benmanes.caffeine.cache.*;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import lombok.Builder;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import wxdgaming.boot2.core.timer.MyClock;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * 咖啡因缓存包装
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-08-21 10:01
 */
public class CaffeineWrapper<K, V> implements Cache<K, V> {

    private final Cache<K, V> cache;

    @Builder
    @SuppressWarnings("unchecked")
    public CaffeineWrapper(Duration expireAfterWrite, Duration expireAfterAccess, CacheLoader<K, V> loader, RemovalListener<K, V> removalListener, boolean notScheduler) {
        Caffeine caffeine = Caffeine.newBuilder()
                .ticker(() -> System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(MyClock.TimeOffset.get()));
        if (expireAfterWrite == null && expireAfterAccess == null)
            throw new IllegalArgumentException("expireAfterWrite and expireAfterAccess null");
        if (expireAfterWrite != null && expireAfterAccess != null)
            throw new IllegalStateException("expireAfterWrite or expireAfterAccess can not be set");
        if (expireAfterWrite != null)
            caffeine.expireAfterWrite(expireAfterWrite);
        else
            caffeine.expireAfterAccess(expireAfterAccess);
        if (removalListener != null)
            caffeine.removalListener(removalListener);
        if (!notScheduler)
            caffeine.scheduler(Scheduler.systemScheduler());
        if (loader != null) {
            cache = caffeine.build(loader);
        } else {
            cache = caffeine.build();
        }

    }

    @Nullable @Override public V getIfPresent(K key) {
        return cache.getIfPresent(key);
    }

    /**
     * 当构建的是 loadingcache 才可用
     *
     * @param key key
     */
    public V get(K key) {
        if (cache instanceof LoadingCache<K, V> loadingCache)
            return loadingCache.get(key);
        throw new IllegalStateException("cache is not loading");
    }

    @Override public V get(K key, Function<? super K, ? extends V> mappingFunction) {
        return cache.get(key, mappingFunction);
    }

    @Override public Map<K, V> getAllPresent(Iterable<? extends K> keys) {
        return cache.getAllPresent(keys);
    }

    @Override public Map<K, V> getAll(Iterable<? extends K> keys, Function<? super Set<? extends K>, ? extends Map<? extends K, ? extends V>> mappingFunction) {
        return cache.getAll(keys, mappingFunction);
    }

    @Override public void put(K key, @NonNull V value) {
        cache.put(key, value);
    }

    @Override public void putAll(Map<? extends K, ? extends V> map) {
        cache.putAll(map);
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
        return cache.asMap();
    }

    @Override public void cleanUp() {
        cache.cleanUp();
    }

    @Override public Policy<K, V> policy() {
        return cache.policy();
    }
}

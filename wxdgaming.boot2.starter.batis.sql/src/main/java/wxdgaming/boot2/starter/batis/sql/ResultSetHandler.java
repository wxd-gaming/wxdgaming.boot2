package wxdgaming.boot2.starter.batis.sql;

import java.sql.ResultSet;

/**
 * 结果集
 *
 * @author wxd-gaming(無心道, 15388152619)
 * @version 2026-07-23 19:15
 **/
public interface ResultSetHandler<R> {

    public R read(ResultSet resultSet);

}

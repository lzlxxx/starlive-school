package com.starlive.org.handler;

import co.elastic.clients.elasticsearch._types.GeoLocation;
import com.starlive.org.utils.GeoPointConverter;
import com.vividsolutions.jts.geom.Point;
import com.vividsolutions.jts.io.WKBWriter;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@MappedTypes(GeoLocation.class)
public class GeoPointTypeHandler extends BaseTypeHandler<GeoLocation> {

    private final GeoPointConverter converter = new GeoPointConverter();

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, GeoLocation parameter, JdbcType jdbcType)
            throws SQLException {
        byte[] wkb = converter.to(parameter);
        // 使用MySQL的ST_GeomFromWKB函数
        ps.setBytes(i, wkb);
        // 或者使用下面的方式
        // ps.setObject(i, String.format("ST_GeomFromWKB(X'%s', 4326)", 
        //     DatatypeConverter.printHexBinary(wkb)));
    }

    @Override
    public GeoLocation getNullableResult(ResultSet rs, String columnName) throws SQLException {
        byte[] bytes = rs.getBytes(columnName);
        return converter.from(bytes);
    }

    @Override
    public GeoLocation getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        byte[] bytes = rs.getBytes(columnIndex);
        return converter.from(bytes);
    }

    @Override
    public GeoLocation getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        byte[] bytes = cs.getBytes(columnIndex);
        return converter.from(bytes);
    }
}
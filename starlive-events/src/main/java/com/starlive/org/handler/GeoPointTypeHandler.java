package com.starlive.org.handler;

import co.elastic.clients.elasticsearch._types.GeoLocation;
import com.starlive.org.utils.GeoPointConverter;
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
        ps.setBytes(i, converter.to(parameter));
    }

    @Override
    public GeoLocation getNullableResult(ResultSet rs, String columnName) throws SQLException {
        byte[] bytes = rs.getBytes(columnName);
        return bytes == null ? null : converter.from(bytes);
    }

    @Override
    public GeoLocation getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        byte[] bytes = rs.getBytes(columnIndex);
        return bytes == null ? null : converter.from(bytes);
    }

    @Override
    public GeoLocation getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        byte[] bytes = cs.getBytes(columnIndex);
        return bytes == null ? null : converter.from(bytes);
    }
}
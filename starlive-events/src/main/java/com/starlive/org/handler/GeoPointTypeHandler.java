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
        if (parameter.isLatlon()) {
            var latlon = parameter.latlon();
            ps.setString(i, String.format("SRID=4326;POINT(%f %f)", latlon.lon(), latlon.lat()));
        } else if (parameter.isCoords()) {
            var coords = parameter.coords();
            ps.setString(i, String.format("SRID=4326;POINT(%f %f)", coords.get(0), coords.get(1)));
        } else {
            throw new SQLException("Unsupported GeoLocation type");
        }
    }

    @Override
    public GeoLocation getNullableResult(ResultSet rs, String columnName) throws SQLException {
        String point = rs.getString(columnName);
        return parsePoint(point);
    }

    @Override
    public GeoLocation getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        String point = rs.getString(columnIndex);
        return parsePoint(point);
    }

    @Override
    public GeoLocation getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        String point = cs.getString(columnIndex);
        return parsePoint(point);
    }
    
    private GeoLocation parsePoint(String point) {
        if (point == null) {
            return null;
        }
        // 格式：POINT(longitude latitude)
        String[] parts = point.substring(point.indexOf("POINT(") + 6, point.length() - 1).trim().split(" ");
        double longitude = Double.parseDouble(parts[0]);
        double latitude = Double.parseDouble(parts[1]);
        return GeoLocation.of(b -> b.latlon(l -> l
                .lat(latitude)
                .lon(longitude)));
    }
}
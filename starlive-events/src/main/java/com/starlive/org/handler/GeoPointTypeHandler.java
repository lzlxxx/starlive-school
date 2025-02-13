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
            // 注意：MySQL的ST_GeomFromText期望的格式是 lat lon（纬度在前，经度在后）
            double lat = latlon.lat();
            double lon = latlon.lon();
            
            // 验证纬度范围
            if (lat < -90 || lat > 90) {
                throw new SQLException("Latitude must be between -90 and 90 degrees");
            }
            // 验证经度范围
            if (lon < -180 || lon > 180) {
                throw new SQLException("Longitude must be between -180 and 180 degrees");
            }
            
            ps.setString(i, String.format("POINT(%f %f)", lat, lon));
        } else if (parameter.isCoords()) {
            var coords = parameter.coords();
            // 对于coords格式，我们假设第一个值是纬度，第二个值是经度
            double lat = coords.get(0);
            double lon = coords.get(1);
            
            if (lat < -90 || lat > 90) {
                throw new SQLException("Latitude must be between -90 and 90 degrees");
            }
            if (lon < -180 || lon > 180) {
                throw new SQLException("Longitude must be between -180 and 180 degrees");
            }
            
            ps.setString(i, String.format("POINT(%f %f)", lat, lon));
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
        // 格式：POINT(lat lon)
        String coords = point.substring(point.indexOf("(") + 1, point.indexOf(")"));
        String[] parts = coords.split(" ");
        double lat = Double.parseDouble(parts[0]);
        double lon = Double.parseDouble(parts[1]);
        return GeoLocation.of(b -> b.latlon(l -> l
                .lat(lat)
                .lon(lon)));
    }
}
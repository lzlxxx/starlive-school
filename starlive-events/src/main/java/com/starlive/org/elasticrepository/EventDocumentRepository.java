package com.starlive.org.elasticrepository;

import com.starlive.org.pojo.Events;
import com.starlive.org.vo.EventDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventDocumentRepository extends ElasticsearchRepository<EventDocument, Long> {
    /**
     * 搜索活动
     *
     * @param keyword  关键字
     * @param pageable 分页信息
     * @return 事件列表
     */
    @Query("{\n" +
            "  \"bool\": {\n" +
            "    \"should\": [\n" +
            "      { \"wildcard\": { \"description\": { \"value\": \"*?0*\" } } },\n" +  // 中间匹配
            "      { \"wildcard\": { \"organizerName\": { \"value\": \"*?0*\" } } },\n" +  // 中间匹配
            "      { \"wildcard\": { \"location\": { \"value\": \"*?0*\" } } }  \n" +  // 中间匹配
            "    ],\n" +
            "    \"minimum_should_match\": 1\n" +   // 至少匹配一个字段
            "  }\n" +
            "}")
    Page<EventDocument> findEvent(String keyword, Pageable pageable);

    // 自定义方法：在指定位置（Point）和半径（Distance）范围内查询活动
    @Query("{\"bool\": {\"filter\": {\"geo_distance\": {\"distance\": \"?2km\", \"locationPoint\": {\"lat\": ?0, \"lon\": ?1}}}}}")
    Page<EventDocument> findEventsByGeoLocation(double latitude, double longitude, double radius, Pageable pageRequest);


    @Query("{\"bool\": {\"filter\": {\"geo_distance\": {\"distance\": \"?2km\", \"locationPoint\": {\"lat\": ?0, \"lon\": ?1}}}}}")
    List<EventDocument> findEventsByGeoLocationBind(double latitude, double longitude, int radius);

    // 使用@Query注解自定义查询，并结合Pageable实现分页
    @Query("{\"match_all\": {}}")
    Page<EventDocument> findAllWithPagination(Pageable pageable);

}

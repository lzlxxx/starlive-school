package com.starlive.org.service.impl;

import com.starlive.org.enity.VideoTemplateDoc;
import com.starlive.org.dto.resp.VideoTemplateRespDTO;
import com.starlive.org.service.VideoRecommendService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.common.lucene.search.function.CombineFunction;
import org.elasticsearch.common.lucene.search.function.FunctionScoreQuery;
import org.elasticsearch.index.query.functionscore.FunctionScoreQueryBuilder;
import org.elasticsearch.index.query.functionscore.ScoreFunctionBuilders;
import org.redisson.api.RedissonClient;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.elasticsearch.index.query.QueryBuilders;
import org.springframework.data.elasticsearch.client.erhlc.ElasticsearchRestTemplate;
import org.springframework.data.elasticsearch.client.erhlc.NativeSearchQuery;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;


import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class VideoRecommendServiceImpl implements VideoRecommendService {
    private final ElasticsearchTemplate elasticsearchTemplate;
    private final RedissonClient redissonClient;

    /**
     * 线程池，并行对对应标签进行查询，最大程度的利用cpu的性能
     */
    private final ExecutorService executorService = new ThreadPoolExecutor(
            Runtime.getRuntime().availableProcessors(),
            Runtime.getRuntime().availableProcessors(),
            9999,
            TimeUnit.SECONDS,
            new SynchronousQueue<>(),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );
    @Override
    public VideoTemplateRespDTO getVideoFromRecommend() {
        return null;
    }

    /**
     * 获取随机视频
     */
    private List<VideoTemplateDoc> getRandomVideo(){
        // 构建查询
        FunctionScoreQueryBuilder funcQuery = QueryBuilders
                .functionScoreQuery(QueryBuilders.matchAllQuery(),
                        new FunctionScoreQueryBuilder.FilterFunctionBuilder[]{
                                new FunctionScoreQueryBuilder.FilterFunctionBuilder(
                                        ScoreFunctionBuilders.randomFunction()
                                )
                        }
                )
                .scoreMode(FunctionScoreQuery.ScoreMode.SUM)
                .boostMode(CombineFunction.MULTIPLY);
        Query query = new NativeSearchQuery(funcQuery);
        SearchHits<VideoTemplateDoc> searchHits = elasticsearchTemplate.search(query,VideoTemplateDoc.class);
        return searchHits.stream()
                .map(SearchHit::getContent)
                .collect(Collectors.toList());
    }
}

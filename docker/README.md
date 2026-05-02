# StarLive middleware

This workspace uses the following middleware at runtime:

- MySQL
- Redis
- MinIO
- Elasticsearch
- Nacos
- Canal

These were confirmed from the current code and configuration files:

- `MySQL`: `starlive-chat`, `starlive-live`, `starlive-user`, `starlive-video`, `starlive-events`, `starlive-common-interface`
- `Redis`: `starlive-common`, `starlive-common-interface`, `starlive-live`, `starlive-user`, `starlive-video`, `starlive-events`
- `MinIO`: `starlive-chat`, `starlive-user`, `starlive-video`, `starlive-events`, `starlive-common-interface`
- `Elasticsearch`: `starlive-video`, `starlive-events`
- `Nacos`: `starlive-gateway` and nacos-related service/test configs
- `Canal`: `starlive-user` contains a real `CanalListener`, and `starlive-user` / `starlive-events` both declare Canal dependencies

Not included in `docker-compose.yml`:

- `ActiveMQ`: config placeholders exist, but no active dependency/usage was found
- `Redisson`: the project manages the starter version, but the actual runtime dependency is still Redis itself

## Start

```bash
docker compose up -d
```

## Default endpoints

- MySQL: `localhost:3306`
- Redis: `localhost:6379`
- MinIO API: `localhost:9000`
- MinIO Console: `localhost:9001`
- Elasticsearch: `localhost:9200`
- Nacos: `localhost:8848`
- Canal: `localhost:11111`

## Default credentials

- MySQL: `root / root`
- Redis: supports both no-password access and password `starlive123`
- MinIO: `minioadmin / minioadmin`
- Elasticsearch: `elastic / bV1hfVvLspBxv4JGycY1`
- Canal client auth: `root / root`
- Canal destination: `starlive-school`

## Notes

- The source SQL under `sql-script/` contains duplicates, out-of-order statements, and schema drift versus the current code. To keep `docker compose up -d` usable, the actual bootstrap SQL is consolidated in `docker/mysql/init/01-init-starlive.sql`.
- MySQL is configured with `lower_case_table_names=1`, so `StarLive`, `Starlive`, and `starLive` all resolve to the same logical database in Docker.
- The live module's table was aligned to the current JPA entity instead of the older SQL file, because the field sets no longer match.
- MinIO buckets are created automatically: `chat-images`, `user-images`, `video-data`, `video-covers`, `events-cover`.
- If you run the Java services on the host machine, replace any hard-coded `192.168.56.1` middleware address in `application.yml` with `localhost`.

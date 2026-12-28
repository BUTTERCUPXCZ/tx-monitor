# The settings are copied in, not mounted. Docker starts before an extra disk is mounted, and would
# then create empty folders in its place, which gives the disk another name.
FROM clickhouse/clickhouse-server:26.8-alpine
COPY small.xml /etc/clickhouse-server/config.d/small.xml
COPY small-users.xml /etc/clickhouse-server/users.d/small-users.xml

# base image: official xxl-job-admin
FROM xuxueli/xxl-job-admin:3.3.2

# copy postgresql-starter jar to ext-lib
COPY target/xxl-job-postgresql-starter-3.3.2.jar /ext-lib/

# ENTRYPOINT ["sh","-c","java ${LOG_HOME:+-DLOG_HOME=$LOG_HOME} -jar $JAVA_OPTS /app.jar $PARAMS"]

# Use Spring Boot PropertiesLauncher to load /ext-lib as additional classpath.
# PropertiesLauncher supports loader.path for external jars without repacking.
#
# datasource env: -e DB_JDBCURL="jdbc:postgresql://host:5432/dbname?currentSchema=xxl_job" -e DB_UNAME="user" -e DB_UPASS="pass"
# log home: -e LOG_HOME=/data/applogs
# jvm options: -e JAVA_OPTS="-Xms128m -Xmx128m"
# app params: -e PARAMS="--server.port=8080"
ENTRYPOINT ["sh","-c","java ${LOG_HOME:+-DLOG_HOME=$LOG_HOME} $JAVA_OPTS -Dloader.path=/ext-lib -cp  /app.jar org.springframework.boot.loader.launch.PropertiesLauncher $PARAMS"]

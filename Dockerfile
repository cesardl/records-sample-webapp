FROM tomcat:11.0.30-jre21

# webapps.dist ships Tomcat's default manager/docs/examples apps; the image's
# own webapps/ dir already excludes them, this just drops the unused copy.
RUN rm -rf /usr/local/tomcat/webapps.dist

# ROOT.war: the app answers at "/", not under a context path
COPY ./target/*.war /usr/local/tomcat/webapps/ROOT.war

# Wins over app.jdbc.url in jdbc.properties. host.docker.internal is the computer
# running Docker Desktop, where mysql-v9 is published on 3314. The password is not
# in the image: pass APP_JDBC_PASSWORD with `docker run --env-file .env`.
ENV APP_JDBC_URL=jdbc:mysql://host.docker.internal:3314/records?sslMode=REQUIRED&noAccessToProcedureBodies=true

# Java takes "today" from here; the base image runs in UTC, a day ahead in the evening
ENV TZ=America/Lima

EXPOSE 8080

CMD ["catalina.sh", "run"]

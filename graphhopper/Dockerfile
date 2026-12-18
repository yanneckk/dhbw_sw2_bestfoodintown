# Self-hosted GraphHopper routing server (Kartendienst S03 / E04)
# Builds on the Java 21 LTS runtime and uses the official GraphHopper web jar from Maven Central.
FROM eclipse-temurin:21-jre

ARG GRAPHHOPPER_VERSION=11.1
WORKDIR /graphhopper

ADD https://repo1.maven.org/maven2/com/graphhopper/graphhopper-web/${GRAPHHOPPER_VERSION}/graphhopper-web-${GRAPHHOPPER_VERSION}.jar graphhopper-web.jar
COPY config.yml config.yml

# OSM input file (mounted or copied) and graph cache live in /data
ENV OSM_DATEI=/data/osm/testnetz-friedrichshafen.osm
ENV JAVA_OPTS="-Xmx1g"
EXPOSE 8989

# The graph cache is rebuilt on every container start so that a changed OSM file is always used
ENTRYPOINT ["sh", "-c", "rm -rf /tmp/graph-cache && exec java $JAVA_OPTS -Ddw.graphhopper.datareader.file=$OSM_DATEI -Ddw.graphhopper.graph.location=/tmp/graph-cache -jar graphhopper-web.jar server config.yml"]

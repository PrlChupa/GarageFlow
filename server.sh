#!/bin/sh
# Starts only the GarageFlow web server (Linux/macOS). Build first: mvn clean package
# Optional: GARAGEFLOW_PORT=8080 GARAGEFLOW_PASSWORD=your-password ./server.sh
cd "$(dirname "$0")" || exit 1
exec java -jar target/garageflow.jar --server

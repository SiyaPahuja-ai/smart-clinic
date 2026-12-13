Optional jars for building WITHOUT Maven (download from Maven Central, or run `mvn dependency:copy-dependencies`):
  flatlaf-3.5.1.jar            modern look and feel (app works without it, just looks plainer)
  sqlite-jdbc-3.46.0.0.jar     zero-setup database
  mysql-connector-j-8.4.0.jar  only if you point db.url at MySQL
Without any database jar the app automatically falls back to in-memory demo data.

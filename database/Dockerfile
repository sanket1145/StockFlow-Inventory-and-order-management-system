FROM postgres:18

ENV POSTGRES_DB=stockflow_db

COPY init/01-schema.sql /docker-entrypoint-initdb.d/01-schema.sql

EXPOSE 5432
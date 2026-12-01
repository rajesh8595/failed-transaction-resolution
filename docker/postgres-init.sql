-- Runs once, when the Postgres data directory is first created.
-- One database per service; "agents" also holds the pgvector policy index.
create database complaints;
create database orders;
create database agents;

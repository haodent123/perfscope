ALTER TABLE analysis_task
    ADD COLUMN parsed_metadata JSON NULL
        COMMENT 'Structured code metadata from JavaSourceParser (CodeStructure DTO serialized via Jackson)';

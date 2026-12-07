SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF OBJECT_ID(N'dbo.player', N'U') IS NULL
    THROW 50001, 'Apply this migration to the arcade database containing dbo.player.', 1;

IF COL_LENGTH(N'dbo.player', N'pac_hsu') IS NULL
    ALTER TABLE dbo.player ADD pac_hsu int NULL CONSTRAINT DF_player_pac_hsu DEFAULT (0);
IF COL_LENGTH(N'dbo.player', N'pong_hbe') IS NULL
    ALTER TABLE dbo.player ADD pong_hbe int NULL CONSTRAINT DF_player_pong_hbe DEFAULT (0);
IF COL_LENGTH(N'dbo.player', N'pong_hbm') IS NULL
    ALTER TABLE dbo.player ADD pong_hbm int NULL CONSTRAINT DF_player_pong_hbm DEFAULT (0);
IF COL_LENGTH(N'dbo.player', N'pong_hbh') IS NULL
    ALTER TABLE dbo.player ADD pong_hbh int NULL CONSTRAINT DF_player_pong_hbh DEFAULT (0);

IF OBJECT_ID(N'dbo.game_results', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.game_results (
        run_id uniqueidentifier NOT NULL CONSTRAINT PK_game_results PRIMARY KEY,
        player_id int NOT NULL CONSTRAINT FK_game_results_player REFERENCES dbo.player(id),
        game_id varchar(24) NOT NULL,
        game_mode varchar(40) NOT NULL,
        final_score bigint NOT NULL,
        highest_level int NOT NULL,
        completed_levels int NOT NULL,
        outcome varchar(12) NOT NULL,
        duration_ms bigint NOT NULL,
        completed_at datetime2(3) NOT NULL,
        metrics nvarchar(512) NOT NULL CONSTRAINT DF_game_results_metrics DEFAULT (N'{}'),
        CONSTRAINT CK_game_results_metrics CHECK (ISJSON(metrics) = 1),
        CONSTRAINT CK_game_results_values CHECK (
            final_score >= 0 AND highest_level >= 1 AND completed_levels BETWEEN 0 AND highest_level
            AND duration_ms >= 0 AND outcome IN ('VICTORY', 'DEFEAT', 'DRAW', 'TIMEOUT')
        )
    );
    CREATE INDEX IX_game_results_player_date ON dbo.game_results (player_id, completed_at DESC);
    CREATE INDEX IX_game_results_mode_date ON dbo.game_results (game_id, game_mode, completed_at DESC)
        INCLUDE (player_id, final_score);
END;

COMMIT TRANSACTION;

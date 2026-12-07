SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
BEGIN TRANSACTION;

IF OBJECT_ID(N'dbo.player', N'U') IS NULL
    THROW 50002, 'The existing arcade player table is required.', 1;

IF EXISTS (SELECT username FROM dbo.player GROUP BY username HAVING COUNT(*) > 1)
    THROW 50003, 'Duplicate usernames require review before applying this migration.', 1;

IF COL_LENGTH(N'dbo.player', N'password_bcrypt') IS NULL
    ALTER TABLE dbo.player ADD password_bcrypt varchar(60) NULL;

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.player') AND name = N'UX_player_bcrypt_username'
)
    EXEC(N'CREATE UNIQUE INDEX UX_player_bcrypt_username ON dbo.player (username)
           WHERE password_bcrypt IS NOT NULL;');

COMMIT TRANSACTION;

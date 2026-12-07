#!/usr/bin/env python3
"""SQLite smoke test for the v1 -> v2 daily-override migration."""

import sqlite3

connection = sqlite3.connect(":memory:")
connection.execute(
    """CREATE TABLE daily_schedule (
        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
        date TEXT NOT NULL,
        position INTEGER NOT NULL,
        subjectId INTEGER,
        timeStart TEXT NOT NULL,
        timeEnd TEXT NOT NULL
    )"""
)
connection.executemany(
    "INSERT INTO daily_schedule(date, position, subjectId, timeStart, timeEnd) VALUES (?, ?, ?, ?, ?)",
    [
        ("2026-12-01", 0, 1, "08:30", "09:15"),
        ("2026-12-01", 1, 2, "09:20", "10:05"),
        ("2026-12-02", 0, 3, "08:30", "09:15"),
    ],
)

connection.execute(
    """CREATE TABLE IF NOT EXISTS daily_schedule_state (
        date TEXT NOT NULL,
        isOverridden INTEGER NOT NULL,
        PRIMARY KEY(date)
    )"""
)
connection.execute(
    """INSERT OR IGNORE INTO daily_schedule_state(date, isOverridden)
       SELECT DISTINCT date, 1 FROM daily_schedule"""
)

preserved_rows = connection.execute(
    "SELECT COUNT(*) FROM daily_schedule"
).fetchone()[0]
markers = connection.execute(
    "SELECT date, isOverridden FROM daily_schedule_state ORDER BY date"
).fetchall()
assert preserved_rows == 3, preserved_rows
assert markers == [("2026-12-01", 1), ("2026-12-02", 1)], markers
print("ROOM_MIGRATION_SMOKE_TESTS_OK")

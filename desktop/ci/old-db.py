"""create: writes a schema 5 database from the schema Room exported for Android.
check: after the app ran, the database must be migrated and still hold the old task."""
import json
import os
import sqlite3
import sys

action, directory = sys.argv[1], sys.argv[2]
path = os.path.join(directory, "mewori.db")

if action == "create":
    with open("app/schemas/com.mewori.app.data.local.db.MeworiDatabase/5.json") as file:
        schema = json.load(file)["database"]
    os.makedirs(directory, exist_ok=True)
    db = sqlite3.connect(path)
    for entity in schema["entities"]:
        table = entity["tableName"]
        for sql in [entity["createSql"]] + [index["createSql"] for index in entity.get("indices", [])]:
            db.execute(sql.replace("${TABLE_NAME}", table))
    for sql in schema["setupQueries"]:
        db.execute(sql)
    columns = db.execute("PRAGMA table_info(tasks)").fetchall()
    values = {name: (0 if kind in ("INTEGER", "REAL") else "") for _, name, kind, required, _, pk in columns if required and not pk}
    values["title"] = "Task from schema 5"
    names = ", ".join(values)
    marks = ", ".join("?" * len(values))
    db.execute(f"INSERT INTO tasks ({names}) VALUES ({marks})", list(values.values()))
    db.execute("PRAGMA user_version = 5")
    db.commit()
else:
    db = sqlite3.connect(path)
    version = db.execute("PRAGMA user_version").fetchone()[0]
    assert version > 5, f"not migrated, still at {version}"
    kept = db.execute("SELECT COUNT(*) FROM tasks WHERE title = 'Task from schema 5'").fetchone()[0]
    assert kept == 1, "the old task is gone"
    print(f"MIGRATION OK: schema 5 -> {version}")
db.close()

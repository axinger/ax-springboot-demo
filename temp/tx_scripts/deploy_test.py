import os, base64
BASE = os.path.join("D:", "code", "ax-springboot-demo", "ax-springboot2-demo", "a02-spring-boot-db", "a02-02-sync-transaction", "src", "main", "java", "com", "github", "axinger")
REL = "controller/TransactionDemoController.java"
ENCODED = "Ly8gQ29tbWVudApwYWNrYWdlIHRlc3Q7CnB1YmxpYyBjbGFzcyBUZXN0IHsKICAgIC8vIGhlbGxvCn0K"
content = base64.b64decode(ENCODED).decode("utf-8")
full = os.path.join(BASE, REL)
os.makedirs(os.path.dirname(full), exist_ok=True)
with open(full, "w", encoding="utf-8") as f:
    f.write(content)
print(f"[OK] {REL} ({len(content)} chars)")

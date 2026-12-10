import pathlib

repo = pathlib.Path("app/src/main/java/com/yesmin/ai/data/remote/GeminiRepository.kt")
txt = repo.read_text()
txt = txt.replace('val url = "https://googleapis.com"', 'val url = "https://googleapis.com"')
repo.write_text(txt)

exe = pathlib.Path("app/src/main/java/com/yesmin/ai/domain/ActionExecutor.kt")
etxt = exe.read_text()
etxt = etxt.replace('"https://youtube.com"', '"https://youtube.com{Uri.encode(query)}"')
exe.write_text(etxt)
print("✅ URLs fixed!")

MONLIMAR LOST & FOUND - SPLIT VERSION - ECLIPSE READY - JavaSE-25
====================================================
SOURCE: Your PDF - SimpleLostAndFound.java (single file with HTML inside Java)

WHAT WAS SPLIT:
- JAVA: src/monlimar/SimpleLostAndFound.java (login, console menu, server, API)
- JAVA: src/monlimar/Item.java (Item class, was inner class)
- HTML: WebContent/index.html (was loginPage() + buildPage() StringBuilder)
- CSS:  WebContent/css/style.css (was inline style + no CSS)
- JS:   WebContent/js/app.js (was inline <script> FileReader + new login/search/add/claim)

ECLIPSE IMPORT:
1. Eclipse > File > Import > General > Existing Projects into Workspace
2. Select root directory: monlimar-eclipse folder
3. Check MonlimarLostAndFound > Finish

RUN:
1. Right-click src/monlimar/SimpleLostAndFound.java > Run As > Java Application
2. Console asks: 1 Student / 2 Employee, Name, ID (same as PDF)
3. Open browser: http://localhost:5000
4. Web login: same Role/Name/ID, then Search / Add / Claim
5. Console menu still works: 1 Search, 2 Add (Employee), 3 View All, 4 Claim (Employee), 5 Exit

SEED DATA (same as PDF):
- Aquaflask - Personal Belongings - Blue bottle with name tag Mike - 2026-11-18
- Scientific Calculator - Electronics - Black Casio near JHS building - 2026-11-19

API (Java <-> JS):
- GET  /api/items?search=xxx
- POST /api/add (role must be Employee)
- POST /api/claim (role must be Employee)


ECLIPSE JavaSE-25 SETUP:
- Needs JDK 25 installed in Eclipse: Window > Preferences > Java > Installed JREs > Add JDK 25
- Project > Properties > Java Build Path > JRE System Library = JavaSE-25
- Project > Properties > Java Compiler > Compiler compliance level = 25
- .classpath already set to JavaSE-25, .settings/org.eclipse.jdt.core.prefs set to 25

# 83. Open any data file: SQLite, CSV, Parquet, JSON

Slug: `datafile`. Middle group: build only if an earlier app in the same family does well. [Back to the list](README.md)

**In plain words:** A viewer for files that hold tables of data. Office people know Excel files. Programmers and analysts also meet CSV (plain text tables), JSON (nested text), SQLite (a small database in one file) and Parquet (a compressed format for huge tables). Phones can't open most of these.

**What makes it more than basic:** A pocket workbench for data. It opens nearly any table, runs real queries over several files and draws charts. Nothing leaves the phone.

**Who uses it and when:** Programmers, analysts and students of data who get a file while they are away from the computer. They need it for a few minutes and at once.

**How you use it:** You tap a file in an email or a chat and choose this app. It shows the rows and columns like a spreadsheet. You sort by a column, filter, or search. If you know SQL, the language for asking databases questions, you can type a query and save it. A file with millions of rows still opens quickly, because only the visible part is read.

**Example:** A data engineer is at dinner when a colleague writes that last night's file looks wrong. He opens the Parquet file on his phone, sees that one column is empty since 2 AM, and tells them which job to run again.

**The main screens:**

1. **Open:** the last files with their type and size, and a button to choose a new one.
2. **Table:** rows and columns with a fixed header. A tap on a column sorts, filters or shows its smallest, largest and missing values.
3. **Query:** a box for SQL with the names of the columns as buttons. Queries can be saved with a name.
4. **Structure:** the columns and their types, the number of rows, and for Parquet how the file is divided inside.

**More in the full version:**

- **Join files:** a CSV and a Parquet file in one query, like two tables.
- **Charts:** bars, lines and maps from a result, with two taps.
- **Profile:** each column with its spread, gaps, doubles and strange values.
- **Clean up:** split columns, change types and replace values, with the steps saved as a recipe.
- **Parquet inside:** groups, compression and statistics, shown as a picture.
- **Compare:** two versions of a file, with new, missing and changed rows.
- **Large files:** gigabytes opened in pieces, without filling the memory.
- **Notebook:** queries, results and your remarks on one page, saved as a PDF.

**What the first test version has:** Open, sort, filter, search, a query box, and saving the result as CSV. Files stay on the phone. Reviewers of today's viewers say that recent files don't open and queries can't be saved.

**What brings people back:** It becomes the default app for such files, so it opens by itself whenever one arrives.

**The research:** App, medium build. Score 68 of 100. Evidence A.

**Unmet need:** "The recent files list doesn't work as of now" (Mar 2026). "No apparent way to save that query" (Oct 2025).

**Demand:** SQLite Viewer took in about 1.3K new installs in 30 days, out of about 120K so far.

**Main rivals:**

- [SQLite Viewer](https://play.google.com/store/apps/details?id=com.hassaneltantawy.sqliteviewer): 100K+ installs, 3.4 stars, 235 reviews, updated Aug 2024. [1.3K new installs in 30 days](https://www.appbrain.com/app/x/com.hassaneltantawy.sqliteviewer).
- [DB Viewer Pro](https://play.google.com/store/apps/details?id=com.codecraftbysun.DbViewerPro): 100+ installs, no rating yet. [120 new installs in 30 days](https://www.appbrain.com/app/db-viewer-pro/com.codecraftbysun.DbViewerPro).

**How you win:** Large files without loading them whole, saved queries and Parquet, which almost nobody supports.

**How people find it:** "sqlite viewer", "csv viewer large file", "parquet viewer".

**How it earns:** Banner on the file list, interstitial after export. Developers block ads more than most.

**Build:** For the first version: 3 to 4 weeks. Parquet needs a reader library, and a new library needs the owner's yes. The full version adds about 3 to 6 weeks.

**Risks:** Low. Ask for one file at a time, never full storage access.

**First version, in short:** Open, sort, filter, search, SQL box, export CSV.

**Why it is number 83:** The largest one I read is rated 3.4, untouched since August 2024, and still takes in about 1.3K installs a month. A small crowd.

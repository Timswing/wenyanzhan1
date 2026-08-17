import pymysql
c = pymysql.connect(host='localhost', user='root', password='1234', database='wenyanzhan')
cur = c.cursor()
cur.execute("SHOW TABLES LIKE 'export_jobs'")
print('export_jobs:', cur.fetchone())
cur.execute("DESCRIBE export_jobs")
for r in cur.fetchall():
    print(r)
cur.execute("SELECT COUNT(*) FROM export_jobs")
print('rows:', cur.fetchone())
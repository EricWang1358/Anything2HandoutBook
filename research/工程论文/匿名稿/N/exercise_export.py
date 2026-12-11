from export_pages import report


snapshot = sorted([(30, 52), (31, 51), (31, 54), (32, 53), (33, 55)])
for page_size in [2, 3]:
    print(f"page size: {page_size}")
    report("time only", snapshot, page_size, False)
    report("full key", snapshot, page_size, True)

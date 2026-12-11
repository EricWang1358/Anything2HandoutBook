def page_key(row, use_full_key):
    if use_full_key:
        return row
    return row[0]


def export_pages(snapshot, page_size, use_full_key):
    """Read an already sorted snapshot with a positive page size."""
    pages = []
    cursor = None
    while True:
        page = []
        for row in snapshot:
            key = page_key(row, use_full_key)
            if cursor is None or key > cursor:
                page.append(row)
                if len(page) == page_size:
                    break
        if len(page) == 0:
            return pages
        pages.append(page)
        cursor = page_key(page[-1], use_full_key)


def report(label, snapshot, page_size, use_full_key):
    pages = export_pages(snapshot, page_size, use_full_key)
    exported = []
    for page in pages:
        exported.extend(page)
    print(f"{label} pages: {pages}")
    print(f"{label} export: {exported}")
    print(f"{label} matches snapshot: {exported == snapshot}")


if __name__ == "__main__":
    snapshot = sorted([(10, 21), (10, 22), (11, 23)])
    page_size = 1
    report("time only", snapshot, page_size, False)
    report("full key", snapshot, page_size, True)

def cursor_key(row, use_full_key):
    if use_full_key:
        return row
    return row[0]


def export_pages(snapshot, page_size, use_full_key):
    cursor = None
    pages = []
    exported = []

    while True:
        page = []
        for row in snapshot:
            key = cursor_key(row, use_full_key)
            if cursor is None or key > cursor:
                page.append(row)
                if len(page) == page_size:
                    break

        if len(page) == 0:
            return pages, exported

        pages.append(page)
        exported.extend(page)
        cursor = cursor_key(page[-1], use_full_key)


def compare(rows, page_size):
    snapshot = sorted(rows)
    print(f"snapshot={snapshot} page_size={page_size}")
    for label, use_full_key in [("time", False), ("tuple", True)]:
        pages, exported = export_pages(snapshot, page_size, use_full_key)
        print(f"{label} pages={pages} ok={exported == snapshot}")


if __name__ == "__main__":
    compare([(10, 21), (10, 22), (11, 23)], 1)

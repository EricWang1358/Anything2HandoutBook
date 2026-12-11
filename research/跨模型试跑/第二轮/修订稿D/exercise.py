def add_tag(tag, tags=None):
    if tags is None:
        tags = []
    tags.append(tag)
    return tags


supplied = []
first = add_tag("local", supplied)
second = add_tag("remote", supplied)
print(first)
print(second)
print(supplied)

supplied = []
first = add_tag("local", supplied)
second = add_tag("remote")
print(first)
print(second)
print(supplied)


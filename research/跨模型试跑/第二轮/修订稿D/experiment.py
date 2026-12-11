def add_tag_v1(tag, tags=[]):
    tags.append(tag)
    return tags


def add_tag_v2(tag, tags=None):
    if tags is None:
        tags = []
    tags.append(tag)
    return tags


first = add_tag_v1("draft")
print("v1 first:", first)
print("v1 second:", add_tag_v1("review"))
print("v1 first again:", first)

first = add_tag_v2("draft")
print("v2 first:", first)
print("v2 second:", add_tag_v2("review"))
print("v2 first again:", first)

provided_v1 = []
print("v1 returned:", add_tag_v1("manual", provided_v1))
print("v1 provided:", provided_v1)

provided_v2 = []
print("v2 returned:", add_tag_v2("manual", provided_v2))
print("v2 provided:", provided_v2)

print("v2 explicit None:", add_tag_v2("manual", None))


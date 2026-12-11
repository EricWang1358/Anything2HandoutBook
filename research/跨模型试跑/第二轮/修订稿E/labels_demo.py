def original(tag, labels=[]):
    labels.append(tag)
    return labels


def revised(tag, labels=None):
    if labels is None:
        labels = []
    labels.append(tag)
    return labels


if __name__ == "__main__":
    print(original("red"))
    print(original("blue"))
    print(revised("red"))
    print(revised("blue"))

class ImportQueue:
    def __init__(self, reuse_requests):
        self.reuse_requests = reuse_requests
        self.jobs = []

    def submit(self, request_id, contents):
        if self.reuse_requests:
            for saved_id, saved_contents, job_id in self.jobs:
                if saved_id == request_id:
                    if saved_contents != contents:
                        raise ValueError("request content conflict")
                    return job_id

        job_id = f"J{len(self.jobs) + 1}"
        self.jobs.append((request_id, contents, job_id))
        return job_id

    def job_ids(self):
        return [job_id for _, _, job_id in self.jobs]


def submit_after_lost_reply(queue):
    queue.submit("A07", "Q1,A1")  # The service runs, but the first reply is lost.
    reply = queue.submit("A07", "Q1,A1")
    job_ids = queue.job_ids()
    accepted = reply == "J1" and job_ids == ["J1"]
    return reply, job_ids, accepted


def exercise():
    queue = ImportQueue(reuse_requests=True)
    assert queue.submit("A07", "Q1,A1") == "J1"
    try:
        queue.submit("A07", "Q2,A2")
    except ValueError as error:
        assert queue.job_ids() == ["J1"]
        print(f"conflict: {error} jobs={queue.job_ids()}")
    else:
        raise AssertionError("changed content was accepted under the same request id")

    reply = queue.submit("A08", "Q2,A2")
    assert reply == "J2" and queue.job_ids() == ["J1", "J2"]
    print(f"new request: reply={reply} jobs={queue.job_ids()}")


if __name__ == "__main__":
    import sys

    if sys.argv[1:] == ["exercise"]:
        exercise()
    else:
        for label, reuse, expected in [("before", False, False), ("after", True, True)]:
            reply, jobs, accepted = submit_after_lost_reply(ImportQueue(reuse))
            assert accepted == expected
            print(f"{label}: reply={reply} jobs={jobs} accepted={accepted}")

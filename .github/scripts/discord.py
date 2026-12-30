"""Turns the GitHub event of this run into a Discord message (JSON on stdout).

The name and avatar of the message are the ones set on the webhook in Discord.
"""
import json
import os
import re

COLOR = 0xF5C542
MAX_COMMITS = 10


def clean(text, limit):
    """One line, with Discord's formatting characters escaped."""
    text = re.sub(r"([\\`*_~|\[\]<>])", r"\\\1", " ".join(text.split()))
    return text if len(text) <= limit else text[: limit - 1].rstrip("\\") + "…"


def people(commit):
    names = [commit["author"]["name"]]
    names += re.findall(r"^co-authored-by:\s*(.+?)\s*<", commit["message"], re.I | re.M)
    return " + ".join(clean(name, 40) for name in dict.fromkeys(names))


def main():
    with open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8") as file:
        event = json.load(file)

    repo = event["repository"]
    sender = event["sender"]
    branch = os.environ.get("GITHUB_REF_NAME", "main")
    commits = event.get("commits", [])

    if os.environ["GITHUB_EVENT_NAME"] == "workflow_dispatch":
        title, url = f"[{repo['name']}:{branch}] Tin nhắn thử", repo["html_url"]
        lines = ["Kết nối Discord đã hoạt động ✅"]
    elif event.get("deleted") or not commits:
        return
    else:
        title = f"[{repo['name']}:{branch}] {len(commits)} commit mới"
        url = event["compare"] if len(commits) > 1 else commits[0]["url"]
        lines = [
            f"[`{c['id'][:7]}`]({c['url']}) {clean(c['message'].splitlines()[0], 120)}\n-# {people(c)}"
            for c in commits[-MAX_COMMITS:]
        ]
        if len(commits) > MAX_COMMITS:
            lines.insert(0, f"… và {len(commits) - MAX_COMMITS} commit trước đó")

    print(json.dumps({
        "allowed_mentions": {"parse": []},
        "embeds": [{
            "author": {"name": sender["login"], "url": sender["html_url"], "icon_url": sender["avatar_url"]},
            "title": title[:256],
            "url": url,
            "description": "\n".join(lines)[:4000],
            "color": COLOR,
        }],
    }))


main()

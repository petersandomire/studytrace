<img src="./docs/assets/icon/icon.svg" alt="[App Name] icon" width="96">

# StudyTrace

An app that organizes and tracks students' tasks, and tracks sessions based on the time and work completed.

**Start here:** [INDEX](./INDEX.md)

## Team

| Name | Wisc Email |
|------|------------|
| Nick Newcomer | njnewcomer@wisc.edu |
| Peter Sandomire | sandomire@wisc.edu |
| Jiho Han | sjain246@wisc.edu |
| Shreyansh Jain | jhan292@wisc.edu |

**Milestone roles:** [docs/ROLES.md](./docs/ROLES.md)

## Repository Layout

Project documents are at the root of this repository. All app source code is in the `code/` folder.

```
README.md, INDEX.md, spec.md, design.md, plan.md
docs/     Supporting documents and assets
code/     App source code
```

## Setup

| Item | Detail |
|------|--------|
| Development tools | Android Studio |
| Language and SDK | Kotlin with Android SDK |
| Target platform | Android 8.0 (API 26) |

1. Clone this repository, using the **Clone** button on its GitLab page to copy the URL: `git clone https://git.doit.wisc.edu/cdis/cs/courses/cs407/fa2026/teams/T_60/T_60-project`
2. Open the `code/` folder (not the repository root) in your development tool.
3. Firebase is already preconfigured in this repository. No additional configuration required.
4. Select device supporting Android 8.0 or higher, then click run. 

## Checks

Run these commands from the `code/` folder. List only the commands your team has agreed on and confirmed work.

| Check | Command |
|-------|---------|
| Build | ./gradlew assembleDebug |
| Unit tests | ./gradlew test |
| UI tests | ./gradlew connectedAndroidTest |
| Lint | ./gradlew lint |

To confirm the app meets its requirements, check the acceptance criteria in [spec.md](./spec.md). Record results in [docs/TESTING.md](./docs/TESTING.md).

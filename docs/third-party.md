# Third-party code

Modules that carry code from another project. Each entry names the upstream, its licence
and where the notice lives, so a licence check never has to read the sources.

A module can be all rights reserved as a whole and still carry MIT files: the module
`LICENSE` then keeps the upstream notice next to its own terms, and the derived files stay
under the upstream licence. The permissions in the repository-wide [LICENSE](../LICENSE)
add a modpack grant on top; they never take rights away from an upstream licence.

| Module | Upstream | Licence | Notice |
| ------ | -------- | ------- | ------ |
| `sighmonk-advancements` | [alchemyyy/InteractiveAchievmentMessages](https://github.com/alchemyyy/InteractiveAchievmentMessages), branch `1.21.1` | MIT, `Copyright (c) 2026 Alchemyyy` | [sighmonk-advancements/LICENSE](../sighmonk-advancements/LICENSE), [THIRD-PARTY-NOTICES.md](../sighmonk-advancements/THIRD-PARTY-NOTICES.md), and `META-INF/licenses/interactive-achievement-messages-MIT.txt` inside the jar |

Rules for adding an entry:

1. The upstream licence must allow redistribution and modification. Prefer MIT, Apache-2.0
   or a public-domain dedication; an all-rights-reserved project cannot be ported.
2. Keep the upstream permission notice verbatim. It goes into the module `LICENSE`, a
   `THIRD-PARTY-NOTICES.md` and a file inside the jar.
3. Rename the project, the mod id, the packages and the assets. Do not reuse an upstream
   name, icon or README.
4. List the derived files and what changed in `THIRD-PARTY-NOTICES.md`, and add the
   two-line header to every derived source file.
5. Record the upstream branch and commit so a later review can diff against it.

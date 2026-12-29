# Contributing

Open Sudoku development is a community project, and contributions are
welcomed.

First, see if your issue haven’t been yet reported
[here](https://github.com/opensudokuce/opensudoku/issues), then, please, first
discuss the change you wish to make via [a new
issue](https://github.com/opensudokuce/opensudoku/issues/new/choose).

## Contributing Translations

Interested in help to translate Open Sudoku? You can contribute in our
[Weblate team](https://hosted.weblate.org/projects/opensudokuce/).

## Contributing Code

Open pull requests from your own branch, against the branch that fits the
change:

| Your change | Target branch |
|---|---|
| New feature or improvement | `develop` |
| Bug that exists only in `develop` | `develop` |
| Bug that is also in the current beta | `beta` |
| Critical bug in the public version | `main` |
| Any change to the database schema | `develop` |

Start your branch from the branch you are targeting. If you are not sure which
one is right, use `develop` or ask in the issue.

One pull request per fix is enough: the maintainer merges it upward, from
`main` to `beta` and from `beta` to `develop`.

### Here are a few guidelines you should follow before submitting:

1. **License Acceptance:** All contributions must be licensed as [GNU
   GPLv3](LICENSE) or later, with the [App Store
   permission](#app-store-permission) below, to be accepted. By opening a pull
   request you agree to both. Use `git commit --signoff` to acknowledge this.
2. **No Breakage**: New features or changes to existing ones must not
   degrade the user experience.
3. **Coding standards**: best-practices should be followed, comment
   generously, and avoid "clever" algorithms. Refactoring existing messes is
   great, but watch out for breakage.
4. **No large PR**: Try to limit the scope of PR only to the related issue,
   so it will be easier to review and test.
5. **Make your own branch**: When you send us a pull request, please do it
   from your own branch. Avoid using the `develop` branch.

### App Store permission

The app is also meant for Apple's App Store, whose terms may add restrictions
that the GPL does not allow. That's why every contribution comes with this
permission:

> As an additional permission under section 7 of the GNU General Public License,
> version 3 or later, I allow my contributions to Open Sudoku to be distributed
> in compiled form through the Apple App Store, including TestFlight, even if
> the store's terms add restrictions that the GPL does not allow. The complete
> source code of the distributed version must be publicly available under the
> GPL.

You keep the copyright to your work. If your contribution includes code written
by someone else, say so in the pull request: only its author can give this
permission.

### Pull request process

On each pull request GitHub Actions runs a number of checks to make sure there are
no problems.

Take special note of point five of the previous paragraph. Do not use the
`develop` branch, make your own. Not following this step will cause your
pull request to be rejected without even checking it.

#### Signed commits

Commits must be signed. [See here how to set it
up](https://docs.github.com/en/authentication/managing-commit-signature-verification/signing-commits).

## Tips

### Keep your fork up to date

To keep your fork of the repository up to date

1. Add the official repository as a remote (e.g., called `upstream`)

```shell
git remote add upstream git@github.com:opensudokuce/opensudoku.git
```

1. Periodically pull that in to your forked copy of the `develop` branch.

```shell
git pull upstream develop
```

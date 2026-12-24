# Store: Install, Update and Installed on a package (design)

A design, not yet built, for the part of the U11 Store that #365 left out: each package on a store's page offers
**Install**, **Update** or says **Installed**, as the `u-store` mocks show, and installing one installs first the
packages that give it the plugins it needs. It builds on #365 (the Store's ports, use cases, `github-store` adapter and
`ui.store`), and follows the old game's rules (`engine/shell/store.ts` at the tag `ts-final`) except where noted.

The one engine-port change is a new member of `ContentSource`, below. Nothing changes in `Session`, `SystemView`, a
save or a view.

## 1. The `ContentSource` change

`reroll-application/port`, `application.port.output.ContentSource` gains one member:

```kotlin
/**
 * The id of every plugin there is to read, of every kind (adventures, rules, worlds), each once, whichever root it is
 * in and whether or not it can be played: what a store's packages are checked against, to tell which are here already.
 */
fun plugins(): Set<PluginId>
```

- **No default.** `forget()` has one because a source that keeps nothing has nothing to let go of; every source has
  plugins, and a default of none would make every package read as not installed without a compile error to say so.
- **Ids only, no versions.** Whether a package is current is told by the zip's SHA-256 the store lists (section 3), as
  in the old game, so nothing reads a version yet (rule 5). Versions can be added with the first reader that needs one.
- **Callers:** `ListStoresService` (each package's status) and `InstallPackageService` (what is missing, and so the
  order to install in). Nothing else calls it.
- **Implementations:**
  - `YamlContentSource` (`reroll-adapters/output/content-yaml`): `scanPlugins(storage, roots).installed.map { it.id }
    .toSet()`, a fresh scan each call, as `adventures()` does. Every manifest read counts, a plugin whose content has
    findings too: it is installed, whether or not it plays.
  - The fakes that implement `ContentSource` add it: `Shelf` and `Playing` in `reroll-application/usecase`'s
    `commonTest` fixtures, `Bookcase` in the UI's `jvmTest` fixtures, the `shelf` in `save-json`'s
    `SavedToFilesTest`, and `reroll-app/headless`'s test `Playing`. Each answers from the adventures it already
    holds, or with an empty set where it holds none.
  - `reroll-app/installed`, `reroll-app/desktop` and `reroll-app/headless` build their sources with `YamlContentSource`,
    so they need no change.

## 2. The Store's own port changes

These are in the Store's own ports from #365, not the engine's.

### What a store offers: `StoreShelves`

`store.json` already lists what the status and install order need (the Kotlin `store:pack` tool writes it): each
package's `id`, `file`, `size`, `sha256` and `plugins`, each with its `id` and `requires`. #365 reads only titles,
parts and sizes. The output port gets its own types, so the player-facing `OfferedPackage` doesn't carry a hash:

```kotlin
// port.output
interface StoreShelves {
    /** What the store [repo] offers, read with [token] where it has one, or why it couldn't be read. */
    fun index(repo: StoreRepo, token: String?): StoreIndex

    /**
     * The zip of [pkg] from the store [repo], read with [token] where it has one, given only once it is the size and
     * SHA-256 the store lists; or why it couldn't be downloaded.
     */
    fun download(repo: StoreRepo, token: String?, pkg: IndexedPackage): Downloaded
}

sealed interface StoreIndex {
    class Read(packages: List<IndexedPackage>) : StoreIndex
    class Unread(val said: String, val tokenRefused: Boolean) : StoreIndex
}

/** A package as `store.json` lists it. */
class IndexedPackage(
    val id: PackageId, val title: String, val kinds: List<PackageKind>, val size: Long,
    val sha256: String, val file: String, plugins: List<IndexedPlugin>,
)

/** A plugin a package holds, by its [id], and the plugins it [requires]. */
class IndexedPlugin(val id: PluginId, requires: List<PluginId>)

sealed interface Downloaded {
    class Zip(val bytes: ByteArray) : Downloaded
    class Failed(val said: String) : Downloaded
}
```

`StoreShelves.offer` is replaced by `index`. `ListStoresService` turns an index into the player's `StoreOffer`.

### What was installed from where: `StoreInstalls`

This is a new output port. The old game kept the same record in its store state.

```kotlin
// port.output
interface StoreInstalls {
    /** Each package installed from a store: the store it came from and the SHA-256 of the zip installed. */
    fun installed(): Map<PackageId, InstalledFrom>

    /** Records [pkg] as installed from [repo], its zip's [sha256], in place of any earlier record of it. */
    fun keep(pkg: PackageId, repo: StoreRepo, sha256: String)
}

class InstalledFrom(val repo: StoreRepo, val sha256: String)
```

`PackageId` is a value class in `port.input.store` beside `StoreRepo`, checked against the packer's `ID` pattern
(`[a-z0-9][a-z0-9.-]*`).

### What the player sees and does: `port.input.store`

- `OfferedPackage` gains `id: PackageId` and `status: PackageStatus`.
- `PackageStatus` is an enum: `Install`, `Update`, `Installed`.
  - The old game also had `present` (all of its plugins are here from elsewhere). Here that is shown as `Installed`
    with no Update, since the player installed it some other way (section 3).
  - If the UI must tell the two apart, it becomes a fourth value `Present` (drawn as Installed with "from elsewhere"
    under it).
- A new use case, `InstallPackage`:

```kotlin
interface InstallPackage {
    /** Installs the package [pkg] of the store [repo], after the packages that give it the plugins it lacks. */
    operator fun invoke(repo: StoreRepo, pkg: PackageId): PackageInstalled
}

sealed interface PackageInstalled {
    /** Installed: the titles of the packages installed, in the order they went in, [pkg]'s last. */
    class Installed(titles: List<String>) : PackageInstalled
    /** Nothing more was installed, for what [said] tells the player. */
    class Refused(val said: String) : PackageInstalled
}
```

Update is the same call: installing a newer zip over an older copy is what the zip installer already does.

## 3. How "installed" and "update available" are decided

`ListStoresService` reads `content.plugins()` and `installs.installed()` once per listing. Then, for each package of
each store that could be read:

1. **A record exists for its id from this store**, and the package's plugins are all here (or it holds none, as a
   library or art pack does):
   - the record's `sha256` equals the index's: **Installed**;
   - otherwise: **Update**. The store packed a new zip, so a new version.
2. **No record from this store**, but the package holds plugins and every one is in `content.plugins()`:
   **Installed**. It came from a zip, another store or the shipped plugins, so it offers no Update, as in the old
   game.
3. **Anything else**: **Install**.

There is one change from the old game, in rule 1. A record whose plugins are no longer here (the player deleted the
folder) reads as **Install**, not Installed. The old game trusted the record alone. A package with no plugins can't be
checked this way, so its record decides.

The SHA-256 is the version because `store.json` lists no package version. The packer's zips are built
deterministically from the same files, so the hash changes only when the content does.

## 4. Installing, and in what order

`InstallPackageService(list, tokens, shelves, installs, installer: ContentInstaller, content: ContentSource)`:

1. **Read and order.** Read the index of every store added (`shelves.index`, each with its token). Find `pkg` in
   `repo`'s index, refusing if it isn't there ("That package isn't in oldroad-press/tales any more.").
2. **Find what it needs.** Work out the order as the old game's `installOrder` did, ported as is:
   - A plugin the package `requires` that is neither in `content.plugins()` nor in the package itself comes from the
     first package that holds it, looking in `repo`'s own store first, then in the others in the order they were added.
   - Each package that supplies one is visited before the package that needs it, each once.
   - A plugin nobody has refuses the whole install before anything is downloaded: "The Lantern Road needs
     srd52-monsters, which none of your stores has."
3. **Install each, in order.** For each package: `shelves.download`, then `installer.install(bytes)` (the same
   `ContentInstaller` a picked zip goes through, so the same checks, refusals and atomic placing), then
   `installs.keep(id, from, sha256)`.
   - If a step fails, stop there. Packages installed before it stay installed and recorded, and the refusal names
     what failed: "Installed Old Road Rules, but The Lantern Road didn't download: …".
4. **Read again.** After any package went in, call `content.forget()`, as `InstallZipService` does, so the shelf
   reads the new adventures. Then return `Installed` with the titles.

`ZipInstalled.Refused` from the installer is passed to the player as said. `NonePicked` can't happen here.

## 5. What each adapter does

- **`reroll-adapters/output/github-store`**
  - `offerOf` becomes `indexOf`, reading `id`, `file`, `sha256` and `plugins` as well. A package without a valid id,
    a 64-hex `sha256` or a `file` named as a plain zip name makes the whole index unreadable, as any other malformed
    field does now.
  - `GitHubStore.download`:
    - a public store: `github.com/{repo}/releases/download/store/{file}`;
    - a private one: the `store` release through the API, the asset named `file`, then
      `/releases/assets/{id}` with the token. This is the same path as `store.json`, redirects by hand, and the token
      goes only to the API host.
    - The limit is the package's listed `size`, not 1 MiB, and anything over it is refused as it streams.
    - The time limit is per read (idle), not for the whole download, so a slow, large download isn't cut off while
      bytes still arrive.
    - The SHA-256 (the JDK's `MessageDigest`) and size are checked before the bytes are given. Otherwise: "The Lantern
      Road didn't download as the store lists it. Try again, or ask the store's owner to pack it again." (the old
      game's words).
    - A zip over 2 GB is refused before download, since `ContentInstaller` takes a `ByteArray` (U11a's same limit).
  - `StoreInstallsFile` implements `StoreInstalls`: a file `store-installs` beside `stores`, one line a package
    (`<package> <owner/repo> <sha256>`), unreadable lines dropped, replaced whole through a `.writing` file and an
    atomic move, like `StoreListFile`.
- **`reroll-adapters/output/content-yaml`**: `YamlContentSource.plugins()` (section 1). `ZipInstaller` is unchanged.
- **`reroll-app/desktop`**: `storeCases` wires `StoreInstallsFile`, the `ZipInstaller` and the `ContentSource`
  `Desktop` already builds, and `InstallPackageService`.
- **`ui.store`**
  - Each package row gets its button: `Install` (Filled), `Update` (Filled), or `Installed` (a check glyph, not
    pressable), as in the mock. On a phone it sits under the title, full width.
  - `StoreHolder.install(repo, pkg)` runs while `busy`, so nothing else is taken, and the row shows "Installing…".
    Afterwards it lists again and tells "Installed The Lantern Road." or the refusal.
  - The shelf must read its adventures again when the player comes back from the Store. `ShelfHolder` lists again
    after a zip install and when the window comes back to the player; whether coming back by navigation does too is
    to be checked when this is built, and added if not.

## 6. Saves, views and Session

None change.

- **Saves.** A save already stamps the plugins and versions its run was played under, and loading one under changed
  plugins tells the player (`Loaded.Changed`, U3). An update installed from a store is a changed plugin like any
  other, so there is nothing new to keep.
- **Runs.** The Store is reached only from the shelf, never during a run. `content.forget()` after an install is what
  `InstallZipService` already does, so no table kept for a run in play is swapped out under it.
- **Views and Session.** Nothing a run shows changes: the package status is the Store's own data in `port.input.store`.

## 7. Tests

- **Use cases** (`reroll-application/usecase`, with the #365 fakes plus a `Shelf` that knows `plugins()` and a fake
  `StoreInstalls` and `ContentInstaller`):
  - status: Installed when the record's hash matches; Update when it doesn't; Install with no record;
    Installed with no record when every plugin is here; Install when the record stands but its plugins are gone;
    a package with no plugins decided by its record alone; a record from another store reading as not this store's;
  - order: a package needing a plugin from its own store installs that first; one from another store when its own
    has none; a plugin already here skipped; a shared dependency installed once; a cycle installs each once;
  - refusals: a plugin no store has refuses before any download; a download that fails stops there with the earlier
    installs kept and recorded; an installer refusal is passed on as said; a package gone from the index is refused;
  - `content.forget()` is called once after anything installed, and never when nothing was.
- **`ContentSource.plugins`** (`content-yaml`): every plugin of every kind across roots, each id once, a plugin whose
  content has findings included, a later copy of an id not counted twice.
- **`github-store`**:
  - `indexOf` over the packer's own output (a `store.json` `StorePackTest` writes) and over malformed ids, hashes
    and file names;
  - `download` against the loopback `StoreHost`: a public zip; a private one through the API with the token sent
    only to the API host and never on to where the redirect goes; a size or hash that differs, refused; a body that
    runs past its size, cut off; a slow but steady download that isn't timed out; one that stalls, timed out;
  - `StoreInstallsFile`: kept and read back, a record replaced, unreadable lines dropped, written atomically.
- **UI**: `StoreHolderTest` for install, busy, the told words and a refusal. Compose tests for each button by touch and
  by keyboard, and that Installed can't be pressed. `StorePicturesTest` gains `store-packages-desktop` and `-phone`
  (one package of each status) and `store-installing-*`.
- **Architecture**: no new module and no new encoding. `docs/architecture.md`'s port table gains `StoreInstalls` and
  the changed `StoreShelves` and `ContentSource` rows. `generate` is run.

## 8. Left out, and why

- **Removing an installed package from the Store.** The mocks don't show it, and the content folder already lets
  the player delete a plugin's folder.
- **Version ranges.** A package's `requires` is matched by id alone, as in the old game. A plugin present in a version
  its dependent's range refuses is left for the run to tell when it opens, through the plugin choice's own checks, not
  for the Store.
- **Phones.** `download` and the installer are JVM code. A phone's store and installer come with the port (4.4),
  behind the same ports.

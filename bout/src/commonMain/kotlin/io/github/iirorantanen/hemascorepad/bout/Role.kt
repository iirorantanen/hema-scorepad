package io.github.iirorantanen.hemascorepad.bout

/** What the person at the scoreboard is in a pool or tournament, chosen before it starts. It changes no control (ADR 0048), and is sent nowhere but by a scoreboard that joins a tournament, to the one that hosts it (ADR 0050). */
enum class Role(val label: String) {
    REFEREE("Referee"),
    TABLE("Table"),
    TOURNAMENT_MANAGER("Tournament manager"),
}

/** What starts the line of a stored pool or tournament that holds its role, the last line. */
internal const val ROLE_WORD = "role"

/** The line of a stored pool or tournament that holds [this] role: "role table". */
internal val Role.line: String get() = "$ROLE_WORD ${name.lowercase()}"

/** The role of a [line] as [Role.line] wrote it; throws for any other. */
internal fun readRole(line: String): Role = Role.entries.first { it.line == line }

/** The roles offered for a pool, or for a [tournament], which can also have a Tournament manager. */
fun rolesFor(tournament: Boolean): List<Role> = if (tournament) Role.entries else Role.entries - Role.TOURNAMENT_MANAGER

/** The role still chosen once the choice is for a pool, or for a [tournament]: this one, or null where it is not offered. */
fun Role?.whereOffered(tournament: Boolean): Role? = takeIf { it in rolesFor(tournament) }

/** Why a pool, or a [tournament], cannot start with the [role] chosen, or null when it can. */
fun roleProblem(role: Role?, tournament: Boolean): String? = "Choose your role".takeIf { role.whereOffered(tournament) == null }

/** Why a pool of [names], or a tournament of them with more than one [pools], cannot start with the [role] chosen: what [poolNamesProblem] finds first, then [roleProblem]; or null when it can. */
fun startProblem(names: List<String>, pools: Int, role: Role?): String? = poolNamesProblem(names, pools) ?: roleProblem(role, pools > 1)

/** The label of the choice of a role, before a start and in Add shared pool. */
const val YOUR_ROLE = "Your role"

/** The line under the title of an open pool or tournament, and the title of the roles Change opens: "Your role: Table", or "Your role: not chosen" for one stored without a role. */
fun yourRoleText(role: Role?): String = "$YOUR_ROLE: ${if (role == null) "not chosen" else role.label}"

/** Change beside the role of an open pool or tournament, as a screen reader names it. */
const val CHANGE_ROLE_NAME = "Change your role"

/** Cancel of the roles Change opens, as a screen reader names it. */
const val KEEP_ROLE = "Keep your role"

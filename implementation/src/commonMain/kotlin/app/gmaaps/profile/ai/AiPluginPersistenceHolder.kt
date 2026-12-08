package app.gmaaps.profile.ai

import app.gmaaps.core.interfaces.db.PersistenceLayer

/** Interface allowing other modules to access the plugin's persistence layer. */
interface AiPluginPersistenceHolder {
    val persistence: PersistenceLayer
}

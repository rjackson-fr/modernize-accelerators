/***************************************************************************
 *  Copyright 2019-2021 ForgeRock AS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 ***************************************************************************/
package org.forgerock.openam.auth.node.plugin;

import static java.util.Arrays.asList;

import java.security.AccessController;
import java.util.Map;

import org.forgerock.openam.auth.node.AddAttributesToObjectAttributesNode;
import org.forgerock.openam.auth.node.LegacySMCreateForgeRockUser;
import org.forgerock.openam.auth.node.LegacySMLogin;
import org.forgerock.openam.auth.node.LegacySMValidateToken;
import org.forgerock.openam.auth.node.api.AbstractNodeAmPlugin;
import org.forgerock.openam.auth.node.api.Node;
import org.forgerock.openam.plugins.PluginException;
import org.forgerock.openam.services.SiteminderService;

import com.google.common.collect.ImmutableMap;
import com.iplanet.sso.SSOException;
import com.iplanet.sso.SSOToken;
import com.sun.identity.security.AdminTokenAction;
import com.sun.identity.sm.ServiceManager;
import com.sun.identity.sm.SMSException;

/**
 * Plugin that defines the list of nodes that will be installed installed.
 */
public class LegacySMPlugin extends AbstractNodeAmPlugin {

	/**
	 * The plugin version. This must be in semver (semantic version) format.
	 *
	 * @return The version of the plugin.
	 * @see <a href=
	 *      "https://www.osgi.org/wp-content/uploads/SemanticVersioning.pdf">Semantic
	 *      Versioning</a>
	 */
	@Override
	public String getPluginVersion() {
		return "1.3.0";
	}

	/**
	 * Retrieve the Map of list of node classes that the plugin is providing. The
	 * mappings returned describe which nodes have been introduced in which version
	 * of this plugin.
	 * 
	 * @return The list of node classes.
	 */
	@Override
	protected Map<String, Iterable<? extends Class<? extends Node>>> getNodesByVersion() {
		return ImmutableMap.of(getPluginVersion(), asList(LegacySMCreateForgeRockUser.class, LegacySMLogin.class,
				LegacySMValidateToken.class, AddAttributesToObjectAttributesNode.class));
	}

	/**
	 * This method will be called when the version returned by
	 * {@link #getPluginVersion()} is higher than the version already installed.
	 * This method will be called before the {@link #onStartup()} method.
	 *
	 * @param fromVersion The old version of the plugin that has been installed.
	 */
	@Override
	public void upgrade(String fromVersion) throws PluginException {
		// Services. CM-325 moved all SiteminderService attributes into named
		// sub-configuration definitions; the previous flat realm-level
		// configuration is intentionally not carried over (clean break).
		// Upgrading from a pre-1.2.0 schema: remove the old schema so that it is
		// regenerated with the corrected resourceName. Later upgrades must keep
		// the schema so existing realm configuration data survives.
		if (fromVersion == null || fromVersion.isEmpty() || fromVersion.equals("0.0.0")
				|| fromVersion.equals("1.1.0") || fromVersion.equals("1.2.0")) {
			SSOToken adminToken = AccessController.doPrivileged(AdminTokenAction.getInstance());
			try {
				ServiceManager sm = new ServiceManager(adminToken);
				if (sm.getServiceNames().contains("SiteminderService")) {
					sm.removeService("SiteminderService", "1.0");
				}
			} catch (SSOException | SMSException e) {
				throw new PluginException(
						"LegacySMPlugin::upgrade > Failed to remove previous SiteminderService schema", e);
			}
		}

		pluginTools.installService(SiteminderService.class);

		// Nodes
		pluginTools.installAuthNode(LegacySMCreateForgeRockUser.class);
		pluginTools.installAuthNode(LegacySMLogin.class);
		pluginTools.installAuthNode(LegacySMValidateToken.class);
		pluginTools.installAuthNode(AddAttributesToObjectAttributesNode.class);
	}
}
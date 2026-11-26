/***************************************************************************
 *  Copyright 2021 ForgeRock AS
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
package org.forgerock.openam.services;

import java.util.Set;

import org.forgerock.am.config.ServiceComponentConfig;
import org.forgerock.openam.annotations.sm.Attribute;
import org.forgerock.openam.annotations.sm.Config;
import org.forgerock.openam.annotations.sm.Id;
import org.forgerock.openam.annotations.sm.SubConfig;
import org.forgerock.openam.sm.annotations.subconfigs.Multiple;

/**
 * The Siteminder Service, holding multiple named Siteminder cluster
 * configurations per realm. Each cluster encapsulates the Policy Server
 * connection, agent, DMS admin and cookie attributes that were previously
 * configured directly on the realm-level service, allowing more than one
 * Policy Server / web agent pairing (and therefore more than one legacy
 * authentication scheme) to be used within a single realm.
 *
 * @see <a href="https://pingidentity.atlassian.net/browse/CM-325">CM-325</a>
 */
@Config(scope = Config.Scope.REALM, name = "SiteminderService", resourceName = "siteminderService")
public interface SiteminderService extends ServiceComponentConfig {

	/**
	 * Whether this Siteminder service is enabled in the realm.
	 *
	 * @return true if the service is enabled
	 */
	@Attribute(order = 5)
	default Boolean enabled() {
		return true;
	}

	/**
	 * The named Siteminder cluster configurations. Each cluster is a
	 * self-contained set of Policy Server, agent, admin and cookie attributes;
	 * auth nodes select one of them by name.
	 *
	 * @return the named cluster container
	 */
	@SubConfig(descriptionKey = "smclusters")
	Multiple<Named> smclusters();

	/**
	 * A named Siteminder cluster configuration. The {@code @Id} attribute is the
	 * instance name that nodes reference in their "Siteminder cluster"
	 * dropdown.
	 */
	interface Named {

		/**
		 * The name of this cluster, referenced by the auth nodes.
		 *
		 * @return the cluster name
		 */
		@Id
		String name();

		/**
		 * The primary Policy Server IP addresses of this cluster, used for load
		 * balancing. The first entry is used as the single primary server when
		 * failover mode is active. At least one address is required.
		 *
		 * @return the configured primary policy server IP addresses
		 */
		@Attribute(order = 10)
		Set<String> policyServerIPs();

		/**
		 * The failover Policy Server IP addresses of this cluster, contacted in
		 * order when all primary servers become unavailable. May be empty.
		 *
		 * @return the configured failover policy server IP addresses
		 */
		@Attribute(order = 15)
		Set<String> failoverServerIPs();

		/**
		 * The number of consecutive policy server failures after which the agent
		 * fails over from the primary servers to the failover servers. Only
		 * meaningful when at least one failover server is configured.
		 *
		 * @return the configured failover threshold
		 */
		@Attribute(order = 16)
		default Integer failoverThreshold() {
			return 1;
		}

		/**
		 * Siteminder Policy Server Accounting server port (0 for none). Mandatory if
		 * "Is 4x Web agent" config is activated.
		 *
		 * @return the configured accountingPort
		 */
		@Attribute(order = 20)
		Integer accountingPort();

		/**
		 * Siteminder Policy Server Authentication server port (0 for none). Mandatory
		 * if "Is 4x Web agent" config is activated.
		 *
		 * @return the configured authenticationPort
		 */
		@Attribute(order = 30)
		Integer authenticationPort();

		/**
		 * Siteminder Policy Server Authorization server port (0 for none). Mandatory if
		 * "Is 4x Web agent" config is activated.
		 *
		 * @return the configured authorizationPort
		 */
		@Attribute(order = 40)
		Integer authorizationPort();

		/**
		 * Number of initial connections. Mandatory if "Is 4x Web agent" config is
		 * activated.
		 *
		 * @return the configured connectionMin value
		 */
		@Attribute(order = 50)
		Integer connectionMin();

		/**
		 * Maximum number of connections. Mandatory if "Is 4x Web agent" config is
		 * activated.
		 *
		 * @return the configured connectionMax value
		 */
		@Attribute(order = 60)
		Integer connectionMax();

		/**
		 * Number of connections to allocate when out of connections. Mandatory if "Is
		 * 4x Web agent" config is activated.
		 *
		 * @return the configured connectionStep value
		 */
		@Attribute(order = 70)
		Integer connectionStep();

		/**
		 * Connection timeout in seconds. Mandatory if "Is 4x Web agent" config is
		 * activated.
		 *
		 * @return the configured timeout in seconds
		 */
		@Attribute(order = 80)
		Integer timeout();

		/**
		 * The agent name. This name must match the agent name provided to the Policy
		 * Server. The agent name is not case sensitive.
		 *
		 * @return the configured webAgentName
		 */
		@Attribute(order = 90)
		String webAgentName();

		/**
		 * The secret id of the AM secret that contains the web agent shared secret as
		 * defined in the SiteMinder user interface (case sensitive).
		 *
		 * @return the configured webAgentSecretId
		 */
		@Attribute(order = 100)
		String webAgentPasswordSecretId();

		/**
		 * The version of web agent used by the siteminder policy server. Should be True
		 * if the "Is 4x" check box is active on the Siteminder Web Agent.
		 *
		 * @return true if siteminder web agent version is 4x, false otherwise
		 */
		@Attribute(order = 110)
		Boolean is4xAgent();

		/**
		 * Location on the AM instance, where the Siteminder web agent SmHost.conf file
		 * is located. Mandatory if "Is 4x Web agent" configuration is set to false
		 * (disabled).
		 *
		 * @return configured smHostFilePath
		 */
		@Attribute(order = 120)
		String smHostFilePath();

		/**
		 * A debug switch used to activate additional debug information.
		 *
		 * @return configured debug value
		 */
		@Attribute(order = 130)
		Boolean debug();

		/**
		 * CreateForgeRockUser specific configs
		 */

		/**
		 * Distinguished name of the siteminder administrator
		 *
		 * @return the configured smAdminUser
		 */
		@Attribute(order = 140)
		String smAdminUser();

		/**
		 * Password of the siteminder DMS administrator logging in
		 *
		 * @return the configured smAdminPassword
		 */
		@Attribute(order = 150)
		String smAdminPasswordSecretId();

		/**
		 * Name of the siteminder user directory
		 *
		 * @return the configured user directory
		 */
		@Attribute(order = 160)
		String smUserDirectory();

		/**
		 * The user directory root search base. For example, "dc=mycompany,dc=com"
		 *
		 * @return the configured smDirectoryRoot
		 */
		@Attribute(order = 170)
		String smDirectoryRoot();

		/**
		 * The username attribute used to search for a user, given it's username. For
		 * example, "samaccountname"
		 *
		 * @return the configured smUserSearchAttr
		 */
		@Attribute(order = 180)
		String smUserSearchAttr();

		/**
		 * The object class used to define the users -- for example, "user"
		 *
		 * @return the configured smUserSearchClass
		 */
		@Attribute(order = 190)
		String smUserSearchClass();

		/**
		 * Login specific configs
		 */

		/**
		 * The name of the resource to check -- for example, /inventory/.
		 *
		 * @return the configured protectedResource
		 */
		@Attribute(order = 200)
		String protectedResource();

		/**
		 * The action to check for the protected resource -- for example, GET.
		 *
		 * @return the configured protectedResourceAction
		 */
		@Attribute(order = 210)
		String protectedResourceAction();

		/**
		 * Defines the domain for which the SSO token obtained from legacy IAM will be
		 * set
		 *
		 * @return the value for the legacy cookie domain
		 */
		@Attribute(order = 220)
		String legacyCookieDomain();

		/**
		 * Defines the legacy IAM cookie name
		 *
		 * @return the configured legacy IAM cookie name
		 */
		@Attribute(order = 230)
		String legacyCookieName();
	}
}

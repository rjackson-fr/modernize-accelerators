/***************************************************************************
 *  Copyright 2026 ForgeRock AS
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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.iplanet.sso.SSOToken;
import com.iplanet.sso.SSOException;
import com.sun.identity.security.AdminTokenAction;
import com.sun.identity.shared.Constants;
import com.sun.identity.sm.ChoiceValues;
import com.sun.identity.sm.OrganizationConfigManager;
import com.sun.identity.sm.SMSException;
import com.sun.identity.sm.SMSEntry;

import java.security.AccessController;

/**
 * ChoiceValues provider that lists the names of the named Siteminder service
 * definitions configured in the current realm, for display in the auth nodes'
 * "Siteminder service name" dropdown.
 *
 * The console passes the current realm into {@link #getChoiceValues(Map)} via
 * the {@link Constants#ORGANIZATION_NAME} env param; when absent the root
 * suffix is used, matching the behavior of
 * org.forgerock.openam.scripting.service.ScriptChoiceValues.
 */
public class SiteminderServiceNameChoiceValues extends ChoiceValues {

	/** Choice shown when the realm has no definitions configured. */
	static final String NO_DEFINITIONS = "No Siteminder definitions configured in this realm";

	/** The service name under which the definitions are stored. */
	static final String SERVICE_NAME = "SiteminderService";

	/** The sub-configuration name that holds the named definitions. */
	static final String DEFINITIONS_SUBCONFIG = "definitions";

	@Override
	@SuppressWarnings("unchecked")
	public Map getChoiceValues() {
		return getChoiceValues(Collections.emptyMap());
	}

	@Override
	@SuppressWarnings("unchecked")
	public Map getChoiceValues(Map envParams) {
		String realmDn = Optional.ofNullable(envParams)
				.map(params -> (String) params.get(Constants.ORGANIZATION_NAME))
				.filter(dn -> dn != null && !dn.isBlank())
				.orElseGet(() -> SMSEntry.getRootSuffix());
		return getChoiceValuesForRealm(realmDn);
	}

	/**
	 * Reads the names of the SiteminderService sub-configurations in the given
	 * realm using the classic SMS API. Never throws: on any failure the single
	 * NO_DEFINITIONS choice is returned so the console dropdown stays usable.
	 *
	 * @param realmDn
	 *            the realm DN
	 * @return map of definition name to display value
	 */
	public Map getChoiceValuesForRealm(String realmDn) {
		Map<String, String> choices = new LinkedHashMap<>();
		try {
			SSOToken token = AccessController.doPrivileged(AdminTokenAction.getInstance());
			OrganizationConfigManager ocm = new OrganizationConfigManager(token, realmDn);
			// Descend into the definitions container: getSubConfigNames(String)
			// is an LDAP filter on the SAME level, not a path traversal.
			Set<String> names = ocm.getServiceConfig(SERVICE_NAME)
					.getSubConfig(DEFINITIONS_SUBCONFIG)
					.getSubConfigNames();
			if (names == null || names.isEmpty()) {
				choices.put(NO_DEFINITIONS, NO_DEFINITIONS);
			} else {
				for (String name : names) {
					choices.put(name, name);
				}
			}
		} catch (SMSException | SSOException e) {
			choices.put(NO_DEFINITIONS, NO_DEFINITIONS);
		}
		return choices;
	}
}

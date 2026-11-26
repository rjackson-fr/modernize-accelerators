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
package org.forgerock.openam.auth.node;

import static org.forgerock.openam.auth.node.api.SharedStateConstants.PASSWORD;
import static org.forgerock.openam.auth.node.api.SharedStateConstants.REALM;
import static org.forgerock.openam.auth.node.api.SharedStateConstants.USERNAME;
import static org.junit.Assert.assertEquals;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.when;
import static org.mockito.MockitoAnnotations.initMocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.forgerock.json.JsonValue;
import org.forgerock.openam.auth.node.api.ExternalRequestContext;
import org.forgerock.openam.auth.node.api.NodeProcessException;
import org.forgerock.openam.auth.node.api.TreeContext;
import org.forgerock.openam.core.realms.Realm;
import org.forgerock.openam.secrets.Secrets;
import org.forgerock.openam.services.SiteminderService;
import org.forgerock.openam.sm.AnnotatedServiceRegistry;
import org.forgerock.openam.sm.annotations.subconfigs.Multiple;
import org.mockito.Mock;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import com.google.common.collect.ImmutableMap;
import com.iplanet.sso.SSOException;
import com.sun.identity.sm.SMSException;

import netegrity.siteminder.javaagent.AgentAPI;
import netegrity.siteminder.javaagent.InitDef;

public class LegacySMLoginTest {

	@Mock
	LegacySMLogin.LegacyFRConfig smConfig;

	@Mock
	Secrets secrets;

	@Mock
	AnnotatedServiceRegistry serviceRegistry;

	@Mock
	Realm realm;

	@Mock
	AgentAPI agentAPI;

	@Mock
	InitDef initDef;

	@Mock
	SiteminderService realmService;

	@Mock
	Multiple<SiteminderService.Named> smclusters;

	private static final int VALID_CONFIG = 0;
	private static final int INVALID_CONFIG = 1;
	private static final int INVALID_AGENT_CONFIG = 2;
	private static final String FALSE_OUTCOME = "false";
	private static final String TRUE_OUTCOME = "true";
	private static final String LEGACY_COOKIE_NAME = "SMSESSION";
	private static final String CLUSTER_NAME = "test-definition";

	private final UUID nodeId = UUID.randomUUID();

	private final JsonValue sharedState = JsonValue.json(ImmutableMap.of(USERNAME, "demo", REALM, "/"));
	private final JsonValue transientState = JsonValue.json(ImmutableMap.of(PASSWORD, "Passw0rd"));
	private final JsonValue secureState = JsonValue.json("");

	@BeforeMethod
	public void before() throws SMSException, SSOException {
		initMocks(this);
		when(secrets.getRealmSecrets(realm)).thenReturn(null);
		when(agentAPI.init(initDef)).thenReturn(AgentAPI.SUCCESS);
		when(smConfig.siteminderClusterName()).thenReturn(CLUSTER_NAME);
		given(serviceRegistry.getRealmSingleton(SiteminderService.class, realm)).willReturn(Optional.of(realmService));
		given(realmService.smclusters()).willReturn(smclusters);
		given(smclusters.get(CLUSTER_NAME))
				.willReturn((SiteminderService.Named) generateConfigs().get(VALID_CONFIG).orElse(null));
	}

	/**
	 * Given all the correct parameters, the test executes non-mocked method - needs
	 * up and running IDM instance, or mock
	 *
	 * throws Exception
	 */
	@Test
	public void shouldReturnTrueAgentApiInitFailure() throws NodeProcessException {
		LegacySMLogin node = new LegacySMLogin(smConfig, nodeId, realm, secrets, serviceRegistry);
		try {

			node.process(getValidContext());
		} catch (Exception e) {
			assertEquals("LegacySMLogin::process > AgentAPI init failed with status: -1", e.getMessage());
		}
	}

	@Test
	public void testInvalidConfigurationAgent4x() throws NodeProcessException, SMSException, SSOException {
		given(smclusters.get(CLUSTER_NAME))
				.willReturn((SiteminderService.Named) generateConfigs().get(INVALID_CONFIG).orElse(null));
		LegacySMLogin node = new LegacySMLogin(smConfig, nodeId, realm, secrets, serviceRegistry);
		try {
			node.process(getValidContext());
		} catch (Exception e) {
			assertEquals("LegacySMLogin::process > Configuration is not valid for the selected agent type",
					e.getMessage());
		}

	}

	@Test
	public void testInvalidConfigurationAgent5x() throws NodeProcessException, SMSException, SSOException {
		given(smclusters.get(CLUSTER_NAME))
				.willReturn((SiteminderService.Named) generateConfigs().get(INVALID_AGENT_CONFIG).orElse(null));
		LegacySMLogin node = new LegacySMLogin(smConfig, nodeId, realm, secrets, serviceRegistry);
		try {
			node.process(getValidContext());
		} catch (Exception e) {
			assertEquals("LegacySMLogin::process > Configuration is not valid for the selected agent type",
					e.getMessage());
		}

	}

	private List<Optional<SiteminderService.Named>> generateConfigs() {
		SiteminderService.Named validConfigService = new SiteminderService.Named() {
			@Override
			public Set<String> policyServerIPs() {
				return Set.of("96.67.149.166");
			}

			@Override
			public Set<String> failoverServerIPs() {
				return Set.of();
			}

			@Override
			public Integer failoverThreshold() {
				return 1;
			}

			@Override
			public Integer accountingPort() {
				return 44441;
			}

			@Override
			public Integer authenticationPort() {
				return 44442;
			}

			@Override
			public Integer authorizationPort() {
				return 44443;
			}

			@Override
			public Integer connectionMin() {
				return 2;
			}

			@Override
			public Integer connectionMax() {
				return 20;
			}

			@Override
			public Integer connectionStep() {
				return 2;
			}

			@Override
			public Integer timeout() {
				return 60;
			}

			@Override
			public String webAgentName() {
				return "iisagent";
			}

			@Override
			public String webAgentPasswordSecretId() {
				return "iisagentsecretid";
			}

			@Override
		public String name() {
			return CLUSTER_NAME;
		}

		@Override
			public Boolean is4xAgent() {
				return true;
			}

			@Override
			public String smHostFilePath() {
				return null;
			}

			@Override
			public Boolean debug() {
				return true;
			}

			@Override
			public String smAdminUser() {
				return "siteminder";
			}

			@Override
			public String smAdminPasswordSecretId() {
				return "siteminderadminsecretid";
			}

			@Override
			public String smUserDirectory() {
				return "ad";
			}

			@Override
			public String smDirectoryRoot() {
				return "dc=kapstone,dc=com";
			}

			@Override
			public String smUserSearchAttr() {
				return "samaccountname";
			}

			@Override
			public String smUserSearchClass() {
				return "user";
			}

			@Override
			public String protectedResource() {
				return "/sales";
			}

			@Override
			public String protectedResourceAction() {
				return "GET";
			}

			@Override
			public String legacyCookieDomain() {
				return "frdpcloud.com";
			}

			@Override
			public String legacyCookieName() {
				return LEGACY_COOKIE_NAME;
			}
		};

		SiteminderService.Named wrongHostConfigService = new SiteminderService.Named() {
			@Override
			public Set<String> policyServerIPs() {
				return Set.of("10.10.10.10");
			}

			@Override
			public Set<String> failoverServerIPs() {
				return Set.of();
			}

			@Override
			public Integer failoverThreshold() {
				return 1;
			}

			@Override
			public Integer accountingPort() {
				return 0;
			}

			@Override
			public Integer authenticationPort() {
				return 0;
			}

			@Override
			public Integer authorizationPort() {
				return 0;
			}

			@Override
			public Integer connectionMin() {
				return 0;
			}

			@Override
			public Integer connectionMax() {
				return 0;
			}

			@Override
			public Integer connectionStep() {
				return 0;
			}

			@Override
			public Integer timeout() {
				return 60;
			}

			@Override
			public String webAgentName() {
				return "iisagentFake";
			}

			@Override
			public String webAgentPasswordSecretId() {
				return "Passw0rdFake";
			}

			@Override
		public String name() {
			return CLUSTER_NAME;
		}

		@Override
			public Boolean is4xAgent() {
				return true;
			}

			@Override
			public String smHostFilePath() {
				return null;
			}

			@Override
			public Boolean debug() {
				return false;
			}

			@Override
			public String smAdminUser() {
				return "siteminderFake";
			}

			@Override
			public String smAdminPasswordSecretId() {
				return "Kapstone@123Fake";
			}

			@Override
			public String smUserDirectory() {
				return "adFake";
			}

			@Override
			public String smDirectoryRoot() {
				return "dc=kapstone,dc=com";
			}

			@Override
			public String smUserSearchAttr() {
				return "samaccountnameFake";
			}

			@Override
			public String smUserSearchClass() {
				return "user";
			}

			@Override
			public String protectedResource() {
				return "";
			}

			@Override
			public String protectedResourceAction() {
				return "";
			}

			@Override
			public String legacyCookieDomain() {
				return "";
			}

			@Override
			public String legacyCookieName() {
				return "";
			}
		};

		SiteminderService.Named invalidAgentService = new SiteminderService.Named() {
			@Override
			public Set<String> policyServerIPs() {
				return Set.of("96.67.149.166");
			}

			@Override
			public Set<String> failoverServerIPs() {
				return Set.of();
			}

			@Override
			public Integer failoverThreshold() {
				return 1;
			}

			@Override
			public Integer accountingPort() {
				return 44441;
			}

			@Override
			public Integer authenticationPort() {
				return 44442;
			}

			@Override
			public Integer authorizationPort() {
				return 44443;
			}

			@Override
			public Integer connectionMin() {
				return 2;
			}

			@Override
			public Integer connectionMax() {
				return 20;
			}

			@Override
			public Integer connectionStep() {
				return 2;
			}

			@Override
			public Integer timeout() {
				return 60;
			}

			@Override
			public String webAgentName() {
				return "iisagent";
			}

			@Override
			public String webAgentPasswordSecretId() {
				return "iisagentsecretid";
			}

			@Override
		public String name() {
			return CLUSTER_NAME;
		}

		@Override
			public Boolean is4xAgent() {
				return false;
			}

			@Override
			public String smHostFilePath() {
				return null;
			}

			@Override
			public Boolean debug() {
				return true;
			}

			@Override
			public String smAdminUser() {
				return "siteminder";
			}

			@Override
			public String smAdminPasswordSecretId() {
				return "siteminderadminsecretid";
			}

			@Override
			public String smUserDirectory() {
				return "ad";
			}

			@Override
			public String smDirectoryRoot() {
				return "dc=kapstone,dc=com";
			}

			@Override
			public String smUserSearchAttr() {
				return "samaccountname";
			}

			@Override
			public String smUserSearchClass() {
				return "user";
			}

			@Override
			public String protectedResource() {
				return "/sales";
			}

			@Override
			public String protectedResourceAction() {
				return "GET";
			}

			@Override
			public String legacyCookieDomain() {
				return "frdpcloud.com";
			}

			@Override
			public String legacyCookieName() {
				return LEGACY_COOKIE_NAME;
			}
		};

		return List.of(Optional.of(validConfigService), Optional.of(wrongHostConfigService),
				Optional.of(invalidAgentService));
	}

	private TreeContext getValidContext() {
		return new TreeContext(sharedState, transientState, JsonValue.json(""),
				new ExternalRequestContext.Builder().cookies(Map.of(LEGACY_COOKIE_NAME, "SomeCookieValue")).build(),
				new ArrayList<>(), Optional.of("universalId"));
	}

	private TreeContext getContextNoCookies() {
		return new TreeContext(sharedState, transientState, JsonValue.json(""),
				new ExternalRequestContext.Builder().build(), new ArrayList<>(), Optional.of("universalId"));
	}

	private TreeContext getContextNoCredentials() {
		return new TreeContext(sharedState, JsonValue.json(""), JsonValue.json(""),
				new ExternalRequestContext.Builder().build(), new ArrayList<>(), Optional.of("universalId"));
	}

}

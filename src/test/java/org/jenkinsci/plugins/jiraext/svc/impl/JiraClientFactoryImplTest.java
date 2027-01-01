/***************************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 **************************************************************************/
package org.jenkinsci.plugins.jiraext.svc.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import hudson.util.Secret;
import net.rcarz.jiraclient.JiraClient;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.params.HttpConnectionParams;
import org.jenkinsci.plugins.jiraext.JiraExtConfig;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * @author dalvizu
 */
@WithJenkins
public class JiraClientFactoryImplTest {
    @Test
    public void setup(JenkinsRule jenkinsRule) {
        JiraExtConfig.getGlobalConfig().setJiraBaseUrl("https://jira.localhost/local");
        JiraExtConfig.getGlobalConfig().setUsername("JenkinsBot");
        JiraExtConfig.getGlobalConfig().setPassword(Secret.fromString("ChangeMe!"));
        JiraExtConfig.getGlobalConfig().setTimeout(20);

        JiraClientFactoryImpl factory = new JiraClientFactoryImpl();
        JiraClient jiraClient = factory.newJiraClient();

        assertEquals("JenkinsBot", jiraClient.getSelf());

        DefaultHttpClient defaultHttpClient =
                (DefaultHttpClient) jiraClient.getRestClient().getHttpClient();

        assertEquals(20000, HttpConnectionParams.getConnectionTimeout(defaultHttpClient.getParams()));
        assertEquals(20000, HttpConnectionParams.getSoTimeout(defaultHttpClient.getParams()));
    }
}

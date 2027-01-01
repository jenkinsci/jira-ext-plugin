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
package org.jenkinsci.plugins.jiraext.view;

import org.jvnet.hudson.test.JenkinsRule;
import static org.mockito.Mockito.*;

import hudson.EnvVars;
import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.FreeStyleProject;
import hudson.model.StreamBuildListener;
import hudson.model.TaskListener;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jenkinsci.plugins.jiraext.domain.JiraCommit;
import org.jenkinsci.plugins.jiraext.svc.JiraClientSvc;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * @author dalvizu
 */
@WithJenkins
public class AddFixVersionTest {
    public JiraClientSvc jiraClientSvc;

    @BeforeEach
    public void setup() {
        jiraClientSvc = mock(JiraClientSvc.class);
    }

    @Test
    public void testSaveConfig(JenkinsRule jenkinsRule) throws Exception {
        FreeStyleProject project = jenkinsRule.createFreeStyleProject();
        AddFixVersion addFixVersion = new AddFixVersion("FixyFix");
        JiraExtBuildStep builder = new JiraExtBuildStep(
                new SingleTicketStrategy("JENKINS-101"), Arrays.asList((JiraOperationExtension) addFixVersion));
        project.getBuildersList().add(builder);
        jenkinsRule.submit(
                jenkinsRule.createWebClient().getPage(project, "configure").getFormByName("config"));
        JiraExtBuildStep after = project.getBuildersList().get(JiraExtBuildStep.class);
        jenkinsRule.assertEqualBeans(builder, after, "extensions");
    }

    @Test
    public void testAddFixVersion() throws Exception {
        AddFixVersion addFixVersion = new AddFixVersion("Beta Release");
        addFixVersion.setJiraClientSvc(jiraClientSvc);
        AbstractBuild mockBuild = mock(AbstractBuild.class);
        when(mockBuild.getEnvironment(any(TaskListener.class))).thenReturn(new EnvVars());
        List<JiraCommit> jiraCommits = new ArrayList<>();
        jiraCommits.add(new JiraCommit("SSD-101"));
        jiraCommits.add(new JiraCommit("SSD-101"));

        addFixVersion.perform(
                jiraCommits,
                mockBuild,
                mock(Launcher.class),
                new StreamBuildListener(System.out, Charset.defaultCharset()));
        verify(jiraClientSvc, times(1)).addFixVersion(eq("SSD-101"), eq("Beta Release"));
    }

    @Test
    public void testExpandValues() throws Exception {
        AddFixVersion addFixVersion = new AddFixVersion("Beta Release $FOO");
        addFixVersion.setJiraClientSvc(jiraClientSvc);
        AbstractBuild mockBuild = mock(AbstractBuild.class);
        EnvVars envVars = new EnvVars();
        envVars.put("FOO", "BAR");
        when(mockBuild.getEnvironment(any(TaskListener.class))).thenReturn(envVars);
        List<JiraCommit> jiraCommits = new ArrayList<>();
        jiraCommits.add(new JiraCommit("SSD-101"));
        jiraCommits.add(new JiraCommit("SSD-101"));

        addFixVersion.perform(
                jiraCommits,
                mockBuild,
                mock(Launcher.class),
                new StreamBuildListener(System.out, Charset.defaultCharset()));
        verify(jiraClientSvc, times(1)).addFixVersion(eq("SSD-101"), eq("Beta Release BAR"));
    }

    /**
     * An exception updating a ticket should not impact other issues being updated
     */
    @Test
    public void testResiliency() throws Exception {
        AddFixVersion addFixVersion = new AddFixVersion("Beta Release");
        addFixVersion.setJiraClientSvc(jiraClientSvc);
        AbstractBuild mockBuild = mock(AbstractBuild.class);
        when(mockBuild.getEnvironment(any(TaskListener.class))).thenReturn(new EnvVars());
        List<JiraCommit> jiraCommits = new ArrayList<>();
        jiraCommits.add(new JiraCommit("SSD-101"));
        jiraCommits.add(new JiraCommit("SSD-102"));

        doThrow(new RuntimeException("Issue is invalid")).when(jiraClientSvc).addFixVersion("SSD-101", "Beta Release");
        doNothing().when(jiraClientSvc).addFixVersion("SSD-102", "Beta Release");
        addFixVersion.perform(
                jiraCommits,
                mockBuild,
                mock(Launcher.class),
                new StreamBuildListener(System.out, Charset.defaultCharset()));
        // no exception - good!

        verify(jiraClientSvc, times(1)).addFixVersion("SSD-101", "Beta Release");
        verify(jiraClientSvc, times(1)).addFixVersion("SSD-102", "Beta Release");
    }
}

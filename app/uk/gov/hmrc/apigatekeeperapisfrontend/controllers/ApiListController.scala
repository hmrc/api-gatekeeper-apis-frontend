/*
 * Copyright 2023 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.apigatekeeperapisfrontend.controllers

import javax.inject.{Inject, Singleton}
import scala.concurrent.ExecutionContext

import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}

import uk.gov.hmrc.apigatekeeperapisfrontend.controllers.actions.GatekeeperRoleActions
import uk.gov.hmrc.apigatekeeperapisfrontend.services.ApmService
import uk.gov.hmrc.apigatekeeperapisfrontend.utils.CsvHelper.ColumnDefinition
import uk.gov.hmrc.apigatekeeperapisfrontend.utils.{ApiDefinitionView, ApiEndpointView, CsvHelper}
import uk.gov.hmrc.apigatekeeperapisfrontend.views.html.ApiListPage
import uk.gov.hmrc.apiplatform.modules.apis.domain.models.AuthType
import uk.gov.hmrc.apiplatform.modules.common.domain.models.Environment
import uk.gov.hmrc.apiplatform.modules.gkauth.controllers.GatekeeperBaseController
import uk.gov.hmrc.apiplatform.modules.gkauth.services.{LdapAuthorisationService, StrideAuthorisationService}

@Singleton
class ApiListController @Inject() (
    mcc: MessagesControllerComponents,
    strideAuthorisationService: StrideAuthorisationService,
    val ldapAuthorisationService: LdapAuthorisationService,
    apiListPage: ApiListPage,
    apmService: ApmService
  )(implicit override val ec: ExecutionContext
  ) extends GatekeeperBaseController(strideAuthorisationService, mcc) with GatekeeperRoleActions {

  val page: Action[AnyContent] = loggedInOnly() { implicit request =>
    apmService.fetchAllApis()
      .map(_.distinct)
      .map(_.sortBy(_.name.toLowerCase))
      .map(nameContext => Ok(apiListPage(nameContext)))

  }

  val csv: Action[AnyContent] = loggedInOnly() { implicit request =>
    val columnDefinitions: Seq[ColumnDefinition[ApiDefinitionView]] = Seq(
      ColumnDefinition("name", defView => defView.name),
      ColumnDefinition("serviceName", defView => defView.serviceName),
      ColumnDefinition("context", defView => defView.context.value),
      ColumnDefinition("version", defView => defView.versionNbr.value),
      ColumnDefinition("source", defView => defView.versionSource.toString),
      ColumnDefinition("status", defView => defView.status.toString),
      ColumnDefinition("access", defView => defView.access.toString),
      ColumnDefinition("environment", defView => defView.environment.displayText),
      ColumnDefinition("lastPublishedAt", defView => defView.lastPublishedAt.map(_.toString).getOrElse("")),
      ColumnDefinition("openEndpoints", defView => defView.openEndpoints.toString),
      ColumnDefinition("appEndpoints", defView => defView.appEndpoints.toString),
      ColumnDefinition("userEndpoints", defView => defView.userEndpoints.toString),
      ColumnDefinition("totalEndpoints", defView => defView.totalEndpoints.toString),
      ColumnDefinition("mdtpRepoLink", defView => s"https://catalogue.tax.service.gov.uk/repositories/${defView.serviceName}")
    )

    apmService
      .fetchAllApis()
      .map(container =>
        container.sandbox.flatMap(apiDef =>
          apiDef.versionsAsList.map(v =>
            ApiDefinitionView(
              apiDef.name,
              apiDef.serviceName,
              apiDef.context,
              v.versionNbr,
              v.versionSource,
              v.status,
              v.access,
              Environment.Sandbox,
              apiDef.lastPublishedAt,
              v.endpoints.count(e => e.authType == AuthType.None),
              v.endpoints.count(e => e.authType == AuthType.Application),
              v.endpoints.count(e => e.authType == AuthType.User),
              v.endpoints.length
            )
          )
        ) ++ container.production.flatMap(apiDef =>
          apiDef.versionsAsList.map(v =>
            ApiDefinitionView(
              apiDef.name,
              apiDef.serviceName,
              apiDef.context,
              v.versionNbr,
              v.versionSource,
              v.status,
              v.access,
              Environment.Production,
              apiDef.lastPublishedAt,
              v.endpoints.count(e => e.authType == AuthType.None),
              v.endpoints.count(e => e.authType == AuthType.Application),
              v.endpoints.count(e => e.authType == AuthType.User),
              v.endpoints.length
            )
          )
        )
      )
      .map(views => Ok(CsvHelper.toCsvString(columnDefinitions, views)).as("text/csv"))
  }

  val endpointsCsv: Action[AnyContent] = loggedInOnly() { implicit request =>
    val columnDefinitions: Seq[ColumnDefinition[ApiEndpointView]] = Seq(
      ColumnDefinition("name", defView => defView.name),
      ColumnDefinition("serviceName", defView => defView.serviceName),
      ColumnDefinition("context", defView => defView.context.value),
      ColumnDefinition("version", defView => defView.versionNbr.value),
      ColumnDefinition("source", defView => defView.versionSource.toString),
      ColumnDefinition("status", defView => defView.status.toString),
      ColumnDefinition("access", defView => defView.access.toString),
      ColumnDefinition("environment", defView => defView.environment.displayText),
      ColumnDefinition("lastPublishedAt", defView => defView.lastPublishedAt.map(_.toString).getOrElse("")),
      ColumnDefinition("categories", defView => defView.categories.map(_.displayText).mkString("|")),
      ColumnDefinition("uriPattern", defView => defView.uriPattern.toString),
      ColumnDefinition("endpointName", defView => defView.endpointName.toString),
      ColumnDefinition("method", defView => defView.method.toString),
      ColumnDefinition("authType", defView => defView.authType.toString),
      ColumnDefinition("mdtpRepoLink", defView => s"https://catalogue.tax.service.gov.uk/repositories/${defView.serviceName}")
    )

    apmService
      .fetchAllApis()
      .map(container =>
        container.sandbox.flatMap(apiDef =>
          apiDef.versionsAsList.flatMap(version =>
            version.endpoints.map(endpoint =>
              ApiEndpointView(
                apiDef.name,
                apiDef.serviceName,
                apiDef.context,
                version.versionNbr,
                version.versionSource,
                version.status,
                version.access,
                Environment.Sandbox,
                apiDef.lastPublishedAt,
                apiDef.categories,
                endpoint.uriPattern,
                endpoint.endpointName,
                endpoint.method,
                endpoint.authType
              )
            )
          )
        ) ++ container.production.flatMap(apiDef =>
          apiDef.versionsAsList.flatMap(version =>
            version.endpoints.map(endpoint =>
              ApiEndpointView(
                apiDef.name,
                apiDef.serviceName,
                apiDef.context,
                version.versionNbr,
                version.versionSource,
                version.status,
                version.access,
                Environment.Production,
                apiDef.lastPublishedAt,
                apiDef.categories,
                endpoint.uriPattern,
                endpoint.endpointName,
                endpoint.method,
                endpoint.authType
              )
            )
          )
        )
      )
      .map(views => Ok(CsvHelper.toCsvString(columnDefinitions, views)).as("text/csv"))
  }
}

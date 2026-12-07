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

package uk.gov.hmrc.apigatekeeperapisfrontend.utils

import java.io.StringWriter
import java.time.Instant

import uk.gov.hmrc.apiplatform.modules.apis.domain.models.*
import uk.gov.hmrc.apiplatform.modules.common.domain.models.{ApiContext, ApiVersionNbr, Environment}

case class ApiDefinitionView(
    name: String,
    serviceName: ServiceName,
    context: ApiContext,
    versionNbr: ApiVersionNbr,
    versionSource: ApiVersionSource,
    status: ApiStatus,
    access: ApiAccessType,
    environment: Environment,
    lastPublishedAt: Option[Instant],
    openEndpoints: Int,
    appEndpoints: Int,
    userEndpoints: Int,
    totalEndpoints: Int
  )

case class ApiEndpointView(
    name: String,
    serviceName: ServiceName,
    context: ApiContext,
    versionNbr: ApiVersionNbr,
    versionSource: ApiVersionSource,
    status: ApiStatus,
    access: ApiAccessType,
    environment: Environment,
    lastPublishedAt: Option[Instant],
    categories: List[ApiCategory],
    uriPattern: Endpoint.UriPattern,
    endpointName: Endpoint.Name,
    method: HttpMethod,
    authType: AuthType
  )

object CsvHelper {
  case class ColumnDefinition[T](name: String, getValue: T => String)

  def toCsvString[T](csvColumnDefinitions: Seq[ColumnDefinition[T]], data: Seq[T]): String = {
    import org.apache.commons.csv.{CSVFormat, CSVPrinter}

    val headers: Seq[String] = csvColumnDefinitions.map(_.name)

    val format = CSVFormat.RFC4180.builder
      .setHeader(headers*)
      .setRecordSeparator(System.lineSeparator())
      .get()

    val output  = new StringWriter()
    val printer = new CSVPrinter(output, format)

    def getCsvRowValues(dataItem: T): Seq[String] = {
      csvColumnDefinitions.map(_.getValue(dataItem))
    }

    data.foreach(row => printer.printRecord(getCsvRowValues(row)*))

    output.getBuffer.toString
  }
}

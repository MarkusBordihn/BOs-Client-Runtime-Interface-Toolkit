/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.transport;

import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.JsonValue;
import de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data.session.SessionFile;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public final class RuntimeHttpClient {

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final int STATUS_OK = 200;

  private final SessionFile session;
  private final Duration timeout;
  private final HttpClient httpClient;

  public RuntimeHttpClient(SessionFile session, Duration timeout) {
    this.session = session;
    this.timeout = timeout;
    this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
  }

  public JsonValue status() {
    return JsonValue.parse(this.text(this.session.statusUri()));
  }

  public JsonValue contract() {
    return JsonValue.parse(this.text(this.session.contractUri()));
  }

  public Path downloadEvidence(String relativePath, Path target) {
    URI uri = this.session.evidenceUri(relativePath);
    try {
      Files.createDirectories(target.toAbsolutePath().getParent());
      HttpResponse<Path> response =
          this.httpClient.send(this.request(uri), HttpResponse.BodyHandlers.ofFile(target));
      this.verify(uri, response.statusCode());

      return response.body();
    } catch (IOException e) {
      throw new ConnectionClosedException("Unable to read " + uri + ".", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ConnectionClosedException("Interrupted while reading " + uri + ".", e);
    }
  }

  public String text(URI uri) {
    try {
      HttpResponse<String> response =
          this.httpClient.send(this.request(uri), HttpResponse.BodyHandlers.ofString());
      this.verify(uri, response.statusCode());

      return response.body();
    } catch (IOException e) {
      throw new ConnectionClosedException("Unable to read " + uri + ".", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ConnectionClosedException("Interrupted while reading " + uri + ".", e);
    }
  }

  private HttpRequest request(URI uri) {
    return HttpRequest.newBuilder(uri)
        .header(AUTHORIZATION_HEADER, this.session.authorizationHeader())
        .timeout(this.timeout)
        .GET()
        .build();
  }

  private void verify(URI uri, int statusCode) {
    if (statusCode != STATUS_OK) {
      throw new ConnectionClosedException(uri + " answered with status " + statusCode + ".");
    }
  }
}

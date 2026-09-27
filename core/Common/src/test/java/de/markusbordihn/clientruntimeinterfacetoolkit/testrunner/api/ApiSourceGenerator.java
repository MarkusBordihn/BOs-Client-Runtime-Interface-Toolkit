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

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.api;

import com.google.gson.JsonObject;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.capture.CaptureFixtures;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.config.ToolkitConfig;
import de.markusbordihn.clientruntimeinterfacetoolkit.runtime.ToolkitServices;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class ApiSourceGenerator {

  private ApiSourceGenerator() {}

  public static JsonObject contractDocument() {
    ToolkitServices services =
        ToolkitServices.create(ToolkitConfig.DEFAULT, CaptureFixtures::frame);
    try {
      return services.contractCatalog().document();
    } finally {
      services.stop();
    }
  }

  public static void main(String[] arguments) throws IOException {
    Path projectDirectory = Path.of(arguments[0]);
    String license = ApiSources.licenseFrom(projectDirectory.resolve(ApiSources.LICENSE_SOURCE));
    Map<String, String> sources = ApiSources.sources(contractDocument(), license);
    for (Map.Entry<String, String> source : sources.entrySet()) {
      Path target = projectDirectory.resolve(source.getKey());
      Files.createDirectories(target.getParent());
      Files.writeString(target, source.getValue(), StandardCharsets.UTF_8);
    }

    System.out.println("Wrote " + sources.size() + " sources below " + projectDirectory);
  }
}

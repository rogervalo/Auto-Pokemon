package com.rogelio.mx.test;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

/**
 * Gestiona el ciclo de vida compartido de WireMock para las clases de pruebas HTTP.
 */
public abstract class WireMockTestBase {

	protected WireMockServer wireMockServer;

	/** Inicia WireMock en un puerto libre para evitar conflictos con otros procesos. */
	@BeforeClass
	public void startWireMock() {
		wireMockServer = new WireMockServer(options().dynamicPort());
		wireMockServer.start();
	}

	/** Detiene el servidor al terminar la clase, incluso si una prueba falla. */
	@AfterClass(alwaysRun = true)
	public void stopWireMock() {
		if (wireMockServer != null && wireMockServer.isRunning()) {
			wireMockServer.stop();
		}
	}

	/** Elimina stubs y escenarios antes de cada prueba para mantenerlas independientes. */
	@BeforeMethod
	public void resetWireMockStubs() {
		wireMockServer.resetAll();
	}
}

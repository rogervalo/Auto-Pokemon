package com.rogelio.mx.service;

import java.util.Collection;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.rogelio.mx.client.PokemonRepository;
import com.rogelio.mx.models.ContestTypeResult;
import com.rogelio.mx.models.Pokemon;
import com.rogelio.mx.models.PokemonResults;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static com.rogelio.mx.constants.TimeOutConstants.TIMEOUT_FIVE_SECONDS;
import static com.rogelio.mx.constants.ApiConstants.API_BASE_URL;

public class PokemonClientServices {

	private static final Logger LOGGER = LoggerFactory.getLogger(PokemonClientServices.class);
	private static final PokemonClientServices INSTANCE = new PokemonClientServices();

	private final PokemonRepository pokemonRepository;

	private PokemonClientServices() {
		Retrofit retrofit = new Retrofit.Builder().baseUrl(API_BASE_URL)
				.addConverterFactory(GsonConverterFactory.create())
				.client(new OkHttpClient.Builder().connectTimeout(TIMEOUT_FIVE_SECONDS, TimeUnit.SECONDS)
						.readTimeout(TIMEOUT_FIVE_SECONDS, TimeUnit.SECONDS)
						.addInterceptor(new HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
						.build())
				.build();
		pokemonRepository = retrofit.create(PokemonRepository.class);
	}

	public Collection<Pokemon> getPokemonList(int offset, int limit) {
		if (offset < 0) {
			throw new IllegalArgumentException("offset must not be negative");
		}
		if (limit < 1) {
			throw new IllegalArgumentException("limit must be positive");
		}
		Call<PokemonResults> call = pokemonRepository.getPokemonList(offset, limit);
		try {
			Response<PokemonResults> response = call.execute();
			if (!response.isSuccessful()) {
				LOGGER.error("Pokemon list response code: {}", response.code());
				throw new IllegalStateException("Pokemon API returned HTTP " + response.code());
			}
			PokemonResults body = response.body();
			if (body == null || body.getPokemonesList() == null) {
				throw new IllegalStateException("Pokemon API returned an empty response");
			}
			return body.getPokemonesList();
		} catch (java.io.IOException e) {
			LOGGER.error("Could not retrieve the Pokemon list", e);
			throw new IllegalStateException("Could not retrieve the Pokemon list", e);
		}
	}

	public static PokemonClientServices getInstance() {
		return INSTANCE;
	}

	public ContestTypeResult getPokemonContestType() {
		Call<ContestTypeResult> call = pokemonRepository.getContestType();
		try {
			Response<ContestTypeResult> response = call.execute();
			if (!response.isSuccessful()) {
				LOGGER.error("Contest type response code: {}", response.code());
				throw new IllegalStateException("Pokemon API returned HTTP " + response.code());
			}
			ContestTypeResult contestTypeResult = response.body();
			if (contestTypeResult == null || contestTypeResult.getResults() == null) {
				throw new IllegalStateException("Pokemon API returned an empty contest type response");
			}
			return contestTypeResult;
		} catch (java.io.IOException e) {
			LOGGER.error("Could not retrieve contest types", e);
			throw new IllegalStateException("Could not retrieve contest types", e);
		}
	}
}

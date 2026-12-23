package com.rogelio.mx.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.rogelio.mx.models.ContestType;
import com.rogelio.mx.models.Pokemon;

public class PokemonService {
	
	private static final PokemonService INSTANCE = new PokemonService();
	
	private static final Logger LOGGER = LoggerFactory.getLogger(PokemonService.class);
	
	public ArrayList<Pokemon> getPokemones() {
		Collection<Pokemon> pokemons = PokemonClientServices.getInstance().getPokemonList(20, 20);
		return new ArrayList<>(pokemons);
	}
	
	public Pokemon getFirstPokemon() {
		Collection<Pokemon> pokemons = PokemonClientServices.getInstance().getPokemonList(20, 20);
		if (pokemons.isEmpty()) {
			throw new IllegalStateException("The Pokemon API returned no Pokemon");
		}
		return pokemons.iterator().next();
	}
	
	public List<String> getPokemonsContestType() {
		List<ContestType> contestTypeList = new ArrayList<>(PokemonClientServices.getInstance().getPokemonContestType().getResults());
		List<String> contestTypeNames = new ArrayList<>();
		for(ContestType contestType : contestTypeList) {
			contestTypeNames.add(contestType.getName());
			LOGGER.info(contestType.getName());
		}
		return contestTypeNames;
	}
	
	
	public static PokemonService getInstance() {
		return INSTANCE;
	}

	

}

package br.galetocraft.vila;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Uma vila do mundo.
 *
 * @param praca   o meio do largo
 * @param estilo  "sertao", "serra", "fazenda", "rio", "colonia" ou "praia"
 * @param tamanho "sitio", "vila" ou "cidade"
 * @param nome    o nome dela, igual para todos os jogadores
 */
public record Vila(BlockPos praca, String estilo, String tamanho, Component nome) {}

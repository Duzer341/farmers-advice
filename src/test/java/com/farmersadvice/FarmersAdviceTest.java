package com.farmersadvice;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class FarmersAdviceTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(FarmersAdvicePlugin.class);
		RuneLite.main(args);
	}
}
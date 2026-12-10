import 'package:flutter/material.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin.dart';

void main() => runApp(const FlashlightExample());

class FlashlightExample extends StatelessWidget {
  const FlashlightExample({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
    home: Scaffold(
      appBar: AppBar(title: const Text('Демонстрація ліхтарика')),
      body: Builder(
        builder: (context) => Center(
          child: FilledButton(
            onPressed: () async {
              final result = await MyFlashlightPlugin.toggle();
              if (!context.mounted) return;
              ScaffoldMessenger.of(context)
                ..clearSnackBars()
                ..showSnackBar(SnackBar(content: Text(result.name)));
            },
            child: const Text('Перемкнути ліхтарик'),
          ),
        ),
      ),
    ),
  );
}

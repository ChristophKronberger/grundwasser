<script lang="ts">
  import * as ToggleGroup from './toggle-group/index.js';
  import { twMerge } from 'tailwind-merge';
  let { value, options, onChange }: {
    value: string;
    options: readonly { value: string; label: string }[];
    onChange: (value: string) => void;
  } = $props();
</script>
<ToggleGroup.Root type="single" spacing={2} {value} onValueChange={onChange} class="flex flex-wrap gap-2 mb-4" aria-label="Zeitraum">
  {#each options as option}
    <ToggleGroup.Item value={option.value} class={twMerge('control', 'inline-flex items-center justify-center')}>{option.label}</ToggleGroup.Item>
  {/each}
</ToggleGroup.Root>

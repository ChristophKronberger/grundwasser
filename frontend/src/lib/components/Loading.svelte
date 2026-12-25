<script lang="ts">
  let {label,kind='summary'}:{label:string;kind?:'summary'|'shaft'|'graph'}=$props();
</script>
<div class="card loading {kind}" role="status" aria-busy="true">
  <span aria-hidden="true"></span>{label}
</div>
<style>
  .loading{display:grid;place-content:center;justify-items:center;gap:14px;color:var(--muted);text-align:center}
  span{width:28px;height:28px;border:3px solid var(--line);border-top-color:var(--accent);border-radius:50%;animation:turn .85s linear infinite}
  @keyframes turn{to{transform:rotate(360deg)}}
  @media(prefers-reduced-motion:reduce){span{animation:none}}
</style>

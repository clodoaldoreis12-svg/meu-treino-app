# Meu Treino (Android)

App pessoal de treinos. A interface fica em `app/src/main/assets/index.html`; o código nativo (notificações de descanso e lembrete diário, backup na pasta Downloads, seleção de arquivos) fica em `app/src/main/java`.

O GitHub Actions gera o APK a cada envio para `main` (aba Actions → Gerar APK → artefato MeuTreino-apk).

A chave `app/meutreino.keystore` assina o APK para que as atualizações instalem por cima da versão anterior. Ela serve só para este app pessoal; mantenha o repositório privado.

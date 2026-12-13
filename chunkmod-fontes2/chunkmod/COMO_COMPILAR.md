# Como transformar este código em um mod (.jar)

O Minecraft só carrega arquivos .jar. Este ZIP é o código-fonte, então precisa ser compilado.

## Requisitos
- JDK 21 instalado (Temurin/Adoptium, por exemplo)
- Uma IDE é opcional (IntelliJ IDEA Community ajuda, mas dá para compilar só com terminal)

## Passo a passo
1. Baixe o MDK oficial do NeoForge para 1.21.1:
   https://github.com/neoforged/MDK  (escolha a branch/tag da 1.21.1) -> Code -> Download ZIP
2. Extraia o MDK em uma pasta (ex.: C:\meumod).
3. Edite o arquivo `gradle.properties` do MDK e ajuste:
       mod_id=chunkmod
       mod_name=Chunk Destroyer
       mod_group_id=com.exemplo.chunkmod
       mod_version=1.0.0
4. APAGUE os exemplos do MDK:
       src/main/java/com/example/examplemod/   (pasta inteira)
       src/main/templates/META-INF/neoforge.mods.toml  (se existir; o nosso substitui)
5. Copie a pasta `src` deste ZIP para dentro do MDK, mesclando com a `src` existente.
6. Abra o terminal na pasta do MDK e rode:
       Windows:   gradlew.bat build
       Linux/Mac: ./gradlew build
   (a primeira vez baixa muita coisa, pode demorar vários minutos)
7. O mod compilado fica em:  build/libs/chunkmod-1.0.0.jar
8. Coloque ESSE .jar na pasta mods do NeoForge 1.21.1 (o ZIP não vale).

## Se der erro
Copie a mensagem de erro completa do terminal e envie para ajuste do código.

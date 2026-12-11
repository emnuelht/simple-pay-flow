# BR Code (Pix)

Referência das tags usadas na geração do payload Pix em
[`BrCodeService.java`](../src/main/java/com/api/SimplePayFlow/Service/BrCodeService.java).

## Padrão EMV

O BR Code é a implementação brasileira do **EMV QR Code** (modo *Merchant-Presented*),
especificação da EMVCo usada em pagamentos por QR no mundo todo. O Banco Central define
quais campos o Pix usa e o que vai dentro deles; os nomes das constantes no código seguem
a nomenclatura original do EMV.

Cada campo segue o formato **TLV**: `ID (2) + tamanho (2) + valor`. Os campos `26` e `62`
são *templates*: o valor deles é composto por outros campos TLV, com IDs próprios.

**Obrigatoriedade:** `Sim` = obrigatório · `Não` = opcional · `—` = definido no EMV, não usado pelo Pix

---

## Campos principais

O `00` é sempre o primeiro campo e o `63`, sempre o último.

| ID | Constante | Descrição | Obrig. | Valor |
|---|---|---|---|---|
| `00` | `PAYLOAD_FORMAT_INDICATOR` | Versão do payload | Sim | `01` |
| `01` | `POINT_OF_INITIATION_METHOD` | Método de iniciação | Não | `11` reutilizável · `12` uso único |
| `26` | `MERCHANT_ACCOUNT_INFORMATION` | Conta do recebedor | Sim | Template, ver [abaixo](#26--conta-do-recebedor) |
| `52` | `MERCHANT_CATEGORY_CODE` | Categoria do estabelecimento (MCC) | Sim | `0000` quando não informado |
| `53` | `TRANSACTION_CURRENCY` | Moeda (ISO 4217) | Sim | `986` (BRL) |
| `54` | `TRANSACTION_AMOUNT` | Valor | Não | Ex.: `25.90`, até 13 caracteres. Sem ele, o pagador informa o valor |
| `55` | `TIP_OR_CONVENIENCE_INDICATOR` | Gorjeta / taxa de conveniência | — | |
| `58` | `COUNTRY_CODE` | País | Sim | `BR` |
| `59` | `MERCHANT_NAME` | Nome do recebedor | Sim | Até 25 caracteres, sem acentuação |
| `60` | `MERCHANT_CITY` | Cidade do recebedor | Sim | Até 15 caracteres, sem acentuação |
| `61` | `POSTAL_CODE` | CEP | Não | Somente dígitos |
| `62` | `ADDITIONAL_DATA_FIELD_TEMPLATE` | Dados adicionais | Sim | Template, ver [abaixo](#62--dados-adicionais) |
| `63` | `CRC16` | Checksum | Sim | 4 caracteres hexadecimais |

---

## `26` — Conta do recebedor

| ID | Constante | Descrição | Obrig. | Valor |
|---|---|---|---|---|
| `00` | `GUI` | Identificador do arranjo | Sim | `br.gov.bcb.pix` |
| `01` | `PIX_KEY` | Chave Pix | Sim (estático) | E-mail, CPF, CNPJ, telefone ou chave aleatória |
| `02` | `DESCRIPTION` | Mensagem ao pagador | Não | Texto livre, apenas no estático |
| `25` | — | URL do payload | Sim (dinâmico) | URL do PSP sem `https://`; substitui o `01` |

O **GUI** (*Globally Unique Identifier*) indica a qual arranjo de pagamento o template pertence.
O EMV reserva os IDs `26` a `51` para isso, permitindo mais de um meio de pagamento no mesmo QR.

O template inteiro está limitado a 99 caracteres.

**Formato das chaves:** CPF/CNPJ somente dígitos · telefone com `+55` e DDD (`+5598999999999`)
· chave aleatória no formato UUID.

---

## `62` — Dados adicionais

O Pix utiliza apenas o `05`; os demais fazem parte do EMV e são ignorados pelas instituições.

| ID | Constante | Descrição | Pix |
|---|---|---|---|
| `01` | `BILL_NUMBER` | Número da fatura | — |
| `02` | `MOBILE_NUMBER` | Número de celular | — |
| `03` | `STORE_LABEL` | Identificação da loja | — |
| `04` | `LOYALTY_NUMBER` | Número de fidelidade | — |
| `05` | `REFERENCE_LABEL` | **txid** | Sim |
| `06` | `CUSTOMER_LABEL` | Identificação do cliente | — |
| `07` | `TERMINAL_LABEL` | Identificação do terminal | — |
| `08` | `PURPOSE_OF_TRANSACTION` | Finalidade da transação | — |
| `09` | `ADDITIONAL_CONSUMER_DATA_REQUEST` | Solicitação de dados ao pagador | — |

**txid**
- Estático: até 25 caracteres alfanuméricos (`[A-Za-z0-9]`), ou `***` quando não há identificador.
- Dinâmico: sempre `***`; o identificador vem do payload referenciado no `26-25`.

---

## CRC16

Variante **CRC16-CCITT-FALSE** (polinômio `0x1021`, valor inicial `0xFFFF`), com resultado
em 4 dígitos hexadecimais maiúsculos.

O cálculo é feito sobre o payload completo **incluindo** o ID e o tamanho do próprio campo
(`6304`); o resultado é concatenado ao final.

Vetor de teste: `crc16("123456789") == "29B1"`.

---

## Exemplo

```
00020101021226370014br.gov.bcb.pix0115email@teste.com520400005303986540525.905802BR5912LOJA EXEMPLO6008SAO LUIS62070503***63048BB9
```

```
00 02 01                      versão do payload
01 02 12                      uso único
26 37                         conta do recebedor
   ├─ 00 14 br.gov.bcb.pix       GUI
   └─ 01 15 email@teste.com      chave Pix
52 04 0000                    MCC
53 03 986                     BRL
54 05 25.90                   valor
58 02 BR                      país
59 12 LOJA EXEMPLO            nome
60 08 SAO LUIS                cidade
62 07                         dados adicionais
   └─ 05 03 ***                  txid
63 04 8BB9                    CRC16
```

---

## Estático x dinâmico

| | Estático (usado neste projeto) | Dinâmico |
|---|---|---|
| Geração | Localmente, pela aplicação | Pelo PSP, via API |
| Template `26` | GUI + chave (`01`) | GUI + URL (`25`) |
| txid | Definido pela aplicação, ou `***` | `***` |
| Expiração | Não é validada pela instituição | Validada pela instituição |
| Confirmação de pagamento | Não há notificação | Webhook do PSP |

Neste projeto, a expiração e a confirmação de pagamento são simuladas pela própria aplicação.

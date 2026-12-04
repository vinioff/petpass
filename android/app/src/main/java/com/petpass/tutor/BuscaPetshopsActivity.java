package com.petpass.tutor;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.petpass.tutor.models.Petshop;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BuscaPetshopsActivity extends AppCompatActivity {

    private RecyclerView rvPetshops;
    private EditText edtFiltro;
    private final List<Petshop> todosPetshops = new ArrayList<>();
    private final List<Petshop> filtrados = new ArrayList<>();
    private PetshopAdapter adapter;
    private TextView estado;
    private Button btnEstado;
    private boolean carregando;
    private boolean falha;

    private String petId, petNome, planoAtivo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_busca_petshops);

        petId = getIntent().getStringExtra("PET_ID");
        petNome = getIntent().getStringExtra("PET_NOME");
        planoAtivo = getIntent().getStringExtra("PLANO_ATIVO");
        if (planoAtivo == null) planoAtivo = "NENHUM";

        TextView txtInfo = findViewById(R.id.txtInfoPlanoBusca);
        String plano = "NENHUM".equalsIgnoreCase(planoAtivo) ? "Sem plano" : "Plano " + planoAtivo;
        txtInfo.setText(petNome == null || petNome.isBlank() ? plano : petNome + " • " + plano);

        edtFiltro = findViewById(R.id.edtFiltroEndereco);
        rvPetshops = findViewById(R.id.rvPetshops);
        rvPetshops.setLayoutManager(new LinearLayoutManager(this));
        estado = findViewById(R.id.txtEstadoBusca);
        btnEstado = findViewById(R.id.btnEstadoBusca);
        edtFiltro.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(), 0);
            return true;
        });

        adapter = new PetshopAdapter();
        rvPetshops.setAdapter(adapter);

        edtFiltro.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarLista(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        carregarPetshops();
    }

    private void carregarPetshops() {
        if (carregando) return;
        carregando = true;
        atualizarEstado();
        FirebaseFirestore.getInstance().collection("petshops")
                .whereEqualTo("ativo", true)
                .get()
                .addOnSuccessListener(snap -> {
                    falha = snap.getMetadata().isFromCache();
                    if (!falha || !snap.isEmpty() || todosPetshops.isEmpty()) {
                        todosPetshops.clear();
                        for (DocumentSnapshot doc : snap) {
                            Petshop petshop = doc.toObject(Petshop.class);
                            if (petshop != null) {
                                if (petshop.getId() == null) petshop.setId(doc.getId());
                                todosPetshops.add(petshop);
                            }
                        }
                    }
                    carregando = false;
                    filtrarLista(edtFiltro.getText().toString());
                })
                .addOnFailureListener(erro -> {
                    carregando = false;
                    falha = true;
                    atualizarEstado();
                });
    }

    private void filtrarLista(String termo) {
        filtrados.clear();
        String busca = termo.toLowerCase(Locale.ROOT).trim();
        for (Petshop p : todosPetshops) {
            if (busca.isEmpty()
                    || (p.getNome() != null && p.getNome().toLowerCase(Locale.ROOT).contains(busca))
                    || (p.getEndereco() != null && p.getEndereco().toLowerCase(Locale.ROOT).contains(busca))) {
                filtrados.add(p);
            }
        }
        adapter.notifyDataSetChanged();
        atualizarEstado();
    }

    private void atualizarEstado() {
        btnEstado.setVisibility(View.GONE);
        estado.setVisibility(View.VISIBLE);
        estado.setTextColor(getColor(falha && !carregando ? R.color.petpass_erro : R.color.lilas_claro));
        if (carregando) {
            estado.setText("Carregando lojas…");
        } else if (falha) {
            estado.setText(todosPetshops.isEmpty()
                    ? "Não foi possível carregar as lojas. Confira sua conexão."
                    : "Sem conexão para atualizar. Exibindo as lojas já carregadas.");
            btnEstado.setText("Tentar novamente");
            btnEstado.setOnClickListener(v -> carregarPetshops());
            btnEstado.setVisibility(View.VISIBLE);
        } else if (todosPetshops.isEmpty()) {
            estado.setText("Nenhuma loja parceira disponível no momento.");
            btnEstado.setText("Atualizar lojas");
            btnEstado.setOnClickListener(v -> carregarPetshops());
            btnEstado.setVisibility(View.VISIBLE);
        } else if (filtrados.isEmpty()) {
            estado.setText("Nenhuma loja encontrada. Experimente outro nome ou endereço.");
            btnEstado.setText("Limpar busca");
            btnEstado.setOnClickListener(v -> edtFiltro.setText(""));
            btnEstado.setVisibility(View.VISIBLE);
        } else {
            estado.setVisibility(View.GONE);
        }
    }

    private int nivelPlano(String plano) {
        if ("PLATINUM".equalsIgnoreCase(plano)) return 3;
        if ("GOLD".equalsIgnoreCase(plano)) return 2;
        if ("SILVER".equalsIgnoreCase(plano)) return 1;
        return 0;
    }

    class PetshopAdapter extends RecyclerView.Adapter<PetshopAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_petshop, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Petshop loja = filtrados.get(position);
            String exigido = loja.getPlanoMinimoExigido() != null ? loja.getPlanoMinimoExigido() : "SILVER";

            holder.txtNome.setText(loja.getNome() == null ? "Loja parceira" : loja.getNome());
            holder.txtEndereco.setText(loja.getEndereco() == null || loja.getEndereco().isBlank()
                    ? "Endereço não informado" : loja.getEndereco());
            holder.txtPlano.setText("Plano mínimo: " + exigido);

            boolean permitido = nivelPlano(planoAtivo) >= nivelPlano(exigido);

            holder.btnAcao.setStrokeWidth(permitido ? 0 : getResources().getDimensionPixelSize(R.dimen.petpass_borda_botao));
            holder.btnAcao.setStrokeColor(ColorStateList.valueOf(getColor(R.color.petpass_borda)));
            holder.btnAcao.setBackgroundTintList(getColorStateList(
                    permitido ? R.color.petpass_acao : R.color.roxo_escuro_card));
            holder.btnAcao.setTextColor(getColor(permitido ? R.color.roxo_profundo_bg : R.color.branco_suave));

            if (permitido) {
                holder.btnAcao.setText("Agendar horário");
                holder.btnAcao.setOnClickListener(v -> {
                    Intent i = new Intent(BuscaPetshopsActivity.this, AgendamentoActivity.class);
                    i.putExtra("PET_ID", petId);
                    i.putExtra("PET_NOME", petNome);
                    i.putExtra("PETSHOP_ID", loja.getId());
                    i.putExtra("PETSHOP_NOME", loja.getNome());
                    i.putStringArrayListExtra("SERVICOS", loja.getServicosDisponiveis() != null ? new ArrayList<>(loja.getServicosDisponiveis()) : new ArrayList<>());
                    i.putStringArrayListExtra("HORARIOS", loja.getHorariosDisponiveis() != null ? new ArrayList<>(loja.getHorariosDisponiveis()) : new ArrayList<>());
                    startActivity(i);
                });
            } else {
                holder.btnAcao.setText("Ver planos");
                holder.btnAcao.setOnClickListener(v -> {
                    Intent i = new Intent(BuscaPetshopsActivity.this, PlanosActivity.class);
                    i.putExtra("PET_ID", petId);
                    startActivity(i);
                });
            }
        }

        @Override
        public int getItemCount() { return filtrados.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView txtNome, txtEndereco, txtPlano;
            MaterialButton btnAcao;
            ViewHolder(View itemView) {
                super(itemView);
                txtNome = itemView.findViewById(R.id.txtNomeLojaItem);
                txtEndereco = itemView.findViewById(R.id.txtEnderecoLojaItem);
                txtPlano = itemView.findViewById(R.id.txtPlanoExigidoItem);
                btnAcao = itemView.findViewById(R.id.btnAcaoLojaItem);
            }
        }
    }
}
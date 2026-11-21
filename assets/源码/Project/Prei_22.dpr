program Prei_22;

uses
  Forms,
  Rei_22 in 'REI_22.PAS' {Rei40_22};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_22, Rei40_22);
  Application.Run;
end.
